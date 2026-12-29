package xyz.melodylsp.codec.system;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import xyz.melodylsp.codec.MelodyCodecLspEntry;
import xyz.melodylsp.codec.util.LhdcOffloadPath;
import xyz.melodylsp.codec.util.MLog;

/**
 * Experimental: keeps LHDC V5 adaptive bitrate usable while the headset's head tracking is on.
 *
 * <p>ColorOS forwards its head-tracking setting to the native stack through
 * {@code HidHostNativeInterface.setSpatialAudioMode}. With the flag set, the A2DP encoder code
 * caps the adaptive bitrate at index 3 (256 kbps) and leaves OPlus's own rate control for the
 * library's slower one. Reporting the flag as off at this boundary restores both, without
 * touching native code. Head tracking itself runs over HID reports and is not switched here.</p>
 *
 * <p>The stack also relays the flag to the headset, which then shortens its buffer: Enco X3
 * firmware 143 targets 18 packets (90 ms) instead of 128 (640 ms at 192 kHz). The long buffer is
 * what lets the bitrate rise, but it would delay how sound follows the head. That only matters for
 * content the phone itself renders with head tracking, so the flag is hidden for everything else
 * and passed through while {@link SpatialContentMonitor} sees such content.</p>
 *
 * <p>The flag is also passed through when the switch is off, when LE Audio is connected (its
 * group state machine reads the same flag), and when LHDC is encoded by the DSP.</p>
 */
final class SpatialAudioBitrateHook {

    /** Must not block: it is called on the Bluetooth HID handler thread. */
    interface LeAudioProbe {
        boolean isConnected(String mac);
    }

    private static final String CLASS_HID_NATIVE_INTERFACE =
            "com.android.bluetooth.hid.HidHostNativeInterface";
    private static final String CLASS_HID_SERVICE = "com.android.bluetooth.hid.HidHostService";
    /** Named handler on ColorOS 17, anonymous on ColorOS 16. */
    private static final String[] HID_HANDLER_CLASSES = {
            CLASS_HID_SERVICE + "$HidHostServiceHandler",
            CLASS_HID_SERVICE + "$1"
    };
    private static final String METHOD_SET_SPATIAL = "setSpatialAudioMode";

    private final MelodyCodecLspEntry module;
    private final ClassLoader classLoader;
    private final LeAudioProbe leAudioProbe;
    private final State state = new State();
    private final SpatialContentMonitor contentMonitor =
            new SpatialContentMonitor(this::onSpatialContentChanged);
    private volatile Method nativeSetter;
    private volatile Object nativeInterface;
    /** The stack's own HID thread; re-applies must not race the vendor's calls. */
    private volatile Looper hidLooper;

    SpatialAudioBitrateHook(
            MelodyCodecLspEntry module, ClassLoader classLoader, LeAudioProbe leAudioProbe) {
        this.module = module;
        this.classLoader = classLoader;
        this.leAudioProbe = leAudioProbe;
    }

    void install() {
        try {
            Class<?> cls = Class.forName(CLASS_HID_NATIVE_INTERFACE, false, classLoader);
            Method setter = cls.getDeclaredMethod(
                    METHOD_SET_SPATIAL, byte[].class, boolean.class);
            setter.setAccessible(true);
            module.hook(setter).intercept(chain -> {
                Object[] args = chain.getArgs().toArray();
                if (!(args[0] instanceof byte[]) || !(args[1] instanceof Boolean)) {
                    return chain.proceed();
                }
                nativeInterface = chain.getThisObject();
                Looper looper = Looper.myLooper();
                if (looper != null) hidLooper = looper;
                byte[] address = (byte[]) args[0];
                boolean requested = (Boolean) args[1];
                boolean forwarded = state.onRequest(address, requested, canHide(address));
                MLog.event("bt.spatial.mode",
                        "device", State.redactedKey(address),
                        "requested", requested,
                        "forwarded", forwarded,
                        "switch", state.isEnabled(),
                        "spatialContent", state.isSpatialContent());
                if (forwarded == requested) return chain.proceed();
                args[1] = forwarded;
                return chain.proceed(args);
            });
            nativeSetter = setter;
            MLog.event("bt.spatial.hook", "count", 1,
                    "deoptimizedCallers", deoptimizeCallers());
        } catch (Throwable t) {
            // ROMs without this HID path keep their stock behaviour; count=0 reaches the module
            // page through StatusProbe, which greys the switch out.
            MLog.event("bt.spatial.hook", "count", 0,
                    "reason", t.getClass().getSimpleName());
        }
    }

    /**
     * Applies the switch to a headset that already has head tracking on, without a reconnect.
     * Main thread only.
     */
    void setEnabled(Context context, boolean enabled, String reason) {
        if (enabled == state.isEnabled()) return;
        if (enabled) {
            // First, so that content already playing decides what the re-apply below forwards.
            contentMonitor.start(context);
        } else {
            contentMonitor.stop();
            state.setSpatialContent(false);
        }
        state.setEnabled(enabled);
        MLog.event("bt.spatial.switch", "enabled", enabled, "reason", reason);
        reapply();
    }

    private void onSpatialContentChanged(boolean playing) {
        if (!state.setSpatialContent(playing)) return;
        MLog.event("bt.spatial.content", "playing", playing);
        if (state.isEnabled()) reapply();
    }

    private void reapply() {
        Method setter = nativeSetter;
        Object target = nativeInterface;
        Looper looper = hidLooper;
        List<byte[]> devices = state.spatialDevices();
        if (setter == null || target == null || looper == null || devices.isEmpty()) return;
        new Handler(looper).post(() -> {
            for (byte[] address : devices) {
                // Spatial audio may have been turned off while this was queued.
                if (!state.isSpatialRequested(address)) continue;
                try {
                    // Replays the system's own request; the hook decides what is forwarded.
                    setter.invoke(target, address, true);
                } catch (Throwable t) {
                    MLog.w("spatial audio mode re-apply failed", t);
                }
            }
        });
    }

    private boolean canHide(byte[] address) {
        if (LhdcOffloadPath.isOffloaded()) return false;
        String mac = State.key(address);
        if (mac == null) return false;
        try {
            return !leAudioProbe.isConnected(mac);
        } catch (Throwable t) {
            return false;
        }
    }

    /** The setter is a one-line wrapper that ART may inline, which would skip the hook. */
    private int deoptimizeCallers() {
        int count = 0;
        try {
            Class<?> service = Class.forName(CLASS_HID_SERVICE, false, classLoader);
            for (Method method : service.getDeclaredMethods()) {
                if (method.getName().contains("SetSpatialAudioMode") && deoptimize(method)) {
                    count++;
                }
            }
        } catch (Throwable ignored) {
        }
        for (String name : HID_HANDLER_CLASSES) {
            try {
                Class<?> handler = Class.forName(name, false, classLoader);
                if (deoptimize(handler.getDeclaredMethod(
                        "handleMessage", android.os.Message.class))) {
                    count++;
                }
            } catch (Throwable ignored) {
            }
        }
        return count;
    }

    private boolean deoptimize(Method method) {
        try {
            return module.deoptimize(method);
        } catch (Throwable t) {
            return false;
        }
    }

    /** What the system asked for, per headset, and what the native stack should be told. */
    static final class State {
        private final Map<String, byte[]> spatialOn = new LinkedHashMap<>();
        private boolean enabled;
        private boolean spatialContent;

        synchronized boolean isEnabled() {
            return enabled;
        }

        synchronized boolean isSpatialContent() {
            return spatialContent;
        }

        /** Returns true when the value actually changed. */
        synchronized boolean setSpatialContent(boolean value) {
            if (spatialContent == value) return false;
            spatialContent = value;
            return true;
        }

        /** Returns true when the switch actually changed. */
        synchronized boolean setEnabled(boolean value) {
            if (enabled == value) return false;
            enabled = value;
            return true;
        }

        /** Records the system's request and returns the value to forward. */
        synchronized boolean onRequest(byte[] address, boolean requested, boolean canHide) {
            String key = key(address);
            if (key != null) {
                if (requested) {
                    spatialOn.put(key, address.clone());
                } else {
                    spatialOn.remove(key);
                }
            }
            return requested && !(enabled && canHide && !spatialContent);
        }

        synchronized boolean isSpatialRequested(byte[] address) {
            return spatialOn.containsKey(key(address));
        }

        synchronized List<byte[]> spatialDevices() {
            List<byte[]> out = new ArrayList<>();
            for (byte[] address : spatialOn.values()) out.add(address.clone());
            return out;
        }

        static String key(byte[] address) {
            if (address == null || address.length != 6) return null;
            return String.format(Locale.ROOT, "%02X:%02X:%02X:%02X:%02X:%02X",
                    address[0], address[1], address[2], address[3], address[4], address[5]);
        }

        static String redactedKey(byte[] address) {
            String key = key(address);
            return key == null ? "?" : key.substring(0, 2) + "**" + key.substring(15);
        }
    }
}
