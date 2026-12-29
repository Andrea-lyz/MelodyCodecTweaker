package xyz.melodylsp.codec.system;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.lang.reflect.Method;
import java.util.List;

import xyz.melodylsp.codec.util.MLog;

/**
 * Tells whether the phone is rendering spatial content (for example a 7.1.4 track) right now.
 *
 * <p>Only that content is head-tracked on the phone, so only then does the headset's buffer delay
 * how sound follows the head. Plain stereo is not rendered by the phone's spatializer.</p>
 *
 * <p>The per-player flag is a system API since Android 14 and needs MODIFY_AUDIO_ROUTING, which
 * the Bluetooth app holds. Where it cannot be read, content is reported as plain.</p>
 */
final class SpatialContentMonitor {

    interface Listener {
        void onSpatialContentChanged(boolean playing);
    }

    private final Listener listener;
    private final Gate gate = new Gate();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable reevaluate = this::evaluate;
    private AudioManager audioManager;
    private AudioManager.AudioPlaybackCallback callback;
    private List<AudioPlaybackConfiguration> players;
    private Method isActive;
    private Method isSpatialized;

    SpatialContentMonitor(Listener listener) {
        this.listener = listener;
    }

    /** Main thread only. The listener has been told the current state when this returns. */
    void start(Context context) {
        if (callback != null || context == null) return;
        try {
            isActive = AudioPlaybackConfiguration.class.getMethod("isActive");
            isSpatialized = AudioPlaybackConfiguration.class.getMethod("isSpatialized");
            audioManager = context.getSystemService(AudioManager.class);
            AudioManager.AudioPlaybackCallback created = new AudioManager.AudioPlaybackCallback() {
                @Override
                public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> configs) {
                    if (callback != this) return;
                    players = configs;
                    evaluate();
                }
            };
            audioManager.registerAudioPlaybackCallback(created, handler);
            callback = created;
            players = audioManager.getActivePlaybackConfigurations();
            evaluate();
            MLog.event("bt.spatial.monitor", "available", true);
        } catch (Throwable t) {
            stop();
            MLog.event("bt.spatial.monitor", "available", false,
                    "reason", t.getClass().getSimpleName());
        }
    }

    /** Main thread only. */
    void stop() {
        handler.removeCallbacks(reevaluate);
        AudioManager.AudioPlaybackCallback registered = callback;
        callback = null;
        players = null;
        gate.reset();
        if (registered == null) return;
        try {
            audioManager.unregisterAudioPlaybackCallback(registered);
        } catch (Throwable t) {
            MLog.w("spatial content monitor unregister failed", t);
        }
    }

    private void evaluate() {
        handler.removeCallbacks(reevaluate);
        List<AudioPlaybackConfiguration> current = players;
        if (current == null) return;
        boolean spatial = false;
        boolean plain = false;
        try {
            for (AudioPlaybackConfiguration player : current) {
                if (!Boolean.TRUE.equals(isActive.invoke(player))) continue;
                if (Boolean.TRUE.equals(isSpatialized.invoke(player))) {
                    spatial = true;
                } else if (isMedia(player.getAudioAttributes().getUsage())) {
                    plain = true;
                }
            }
        } catch (Throwable t) {
            MLog.w("spatial content check failed", t);
            return;
        }
        long retryMs = gate.update(spatial, plain, SystemClock.elapsedRealtime());
        listener.onSpatialContentChanged(gate.isSpatial());
        if (retryMs > 0) handler.postDelayed(reevaluate, retryMs);
    }

    private static boolean isMedia(int usage) {
        return usage == AudioAttributes.USAGE_MEDIA
                || usage == AudioAttributes.USAGE_GAME
                || usage == AudioAttributes.USAGE_UNKNOWN;
    }

    /**
     * Spatial content counts at once. Plain content has to play for a moment first, because a new
     * player is reported before its format is known and because tracks and seeks leave short gaps.
     * Silence keeps the last answer, so resuming a paused film starts in the right mode.
     */
    static final class Gate {
        static final long PLAIN_HOLD_MS = 3_000L;

        private boolean spatial;
        private long plainSinceMs = -1L;

        boolean isSpatial() {
            return spatial;
        }

        void reset() {
            spatial = false;
            plainSinceMs = -1L;
        }

        /** Returns after how many milliseconds to ask again, or 0 when nothing is pending. */
        long update(boolean spatialPlaying, boolean plainPlaying, long nowMs) {
            if (spatialPlaying) {
                spatial = true;
                plainSinceMs = -1L;
                return 0L;
            }
            if (!plainPlaying || !spatial) {
                plainSinceMs = -1L;
                return 0L;
            }
            if (plainSinceMs < 0L) plainSinceMs = nowMs;
            long leftMs = PLAIN_HOLD_MS - (nowMs - plainSinceMs);
            if (leftMs > 0L) return leftMs;
            spatial = false;
            plainSinceMs = -1L;
            return 0L;
        }
    }
}
