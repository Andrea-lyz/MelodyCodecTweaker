package xyz.melodylsp.codec.system;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public final class SpatialAudioBitrateHookTest {
    private static final byte[] HEADSET = {(byte) 0xAA, 0x01, 0x02, 0x03, 0x04, (byte) 0xFF};
    private static final byte[] OTHER = {0x10, 0x11, 0x12, 0x13, 0x14, 0x15};

    @Test
    public void defaultOffForwardsTheSystemRequestUnchanged() {
        SpatialAudioBitrateHook.State state = new SpatialAudioBitrateHook.State();
        assertFalse(state.isEnabled());
        assertTrue(state.onRequest(HEADSET, true, true));
        assertFalse(state.onRequest(HEADSET, false, true));
    }

    @Test
    public void enabledHidesOnlyTheOnRequest() {
        SpatialAudioBitrateHook.State state = new SpatialAudioBitrateHook.State();
        assertTrue(state.setEnabled(true));
        assertFalse(state.onRequest(HEADSET, true, true));
        assertFalse(state.onRequest(HEADSET, false, true));
    }

    @Test
    public void leAudioOrOffloadKeepsTheVendorFlagEvenWhenEnabled() {
        SpatialAudioBitrateHook.State state = new SpatialAudioBitrateHook.State();
        state.setEnabled(true);
        assertTrue(state.onRequest(HEADSET, true, false));
    }

    @Test
    public void spatialContentKeepsTheVendorFlagWhileItPlays() {
        SpatialAudioBitrateHook.State state = new SpatialAudioBitrateHook.State();
        state.setEnabled(true);
        assertTrue(state.setSpatialContent(true));
        assertFalse(state.setSpatialContent(true));
        assertTrue(state.onRequest(HEADSET, true, true));
        assertFalse(state.onRequest(HEADSET, false, true));
        assertTrue(state.setSpatialContent(false));
        assertFalse(state.onRequest(HEADSET, true, true));
    }

    @Test
    public void hiddenRequestIsRememberedSoSwitchingOffCanRestoreIt() {
        SpatialAudioBitrateHook.State state = new SpatialAudioBitrateHook.State();
        state.setEnabled(true);
        assertFalse(state.onRequest(HEADSET, true, true));
        assertTrue(state.setEnabled(false));
        List<byte[]> devices = state.spatialDevices();
        assertEquals(1, devices.size());
        assertArrayEquals(HEADSET, devices.get(0));
        assertTrue(state.onRequest(devices.get(0), true, true));
    }

    @Test
    public void onlyHeadsetsWithSpatialAudioOnAreReplayed() {
        SpatialAudioBitrateHook.State state = new SpatialAudioBitrateHook.State();
        state.onRequest(HEADSET, true, true);
        state.onRequest(OTHER, true, true);
        state.onRequest(HEADSET, false, true);
        assertFalse(state.isSpatialRequested(HEADSET));
        assertTrue(state.isSpatialRequested(OTHER));
        assertEquals(1, state.spatialDevices().size());
        assertArrayEquals(OTHER, state.spatialDevices().get(0));
    }

    @Test
    public void repeatedSwitchValueReportsNoChange() {
        SpatialAudioBitrateHook.State state = new SpatialAudioBitrateHook.State();
        assertFalse(state.setEnabled(false));
        assertTrue(state.setEnabled(true));
        assertFalse(state.setEnabled(true));
    }

    @Test
    public void recordedAddressDoesNotAliasTheCallersArray() {
        SpatialAudioBitrateHook.State state = new SpatialAudioBitrateHook.State();
        byte[] mutable = HEADSET.clone();
        state.onRequest(mutable, true, true);
        mutable[0] = 0;
        assertArrayEquals(HEADSET, state.spatialDevices().get(0));
    }

    @Test
    public void addressKeysAreCanonicalAndLogsAreRedacted() {
        assertEquals("AA:01:02:03:04:FF", SpatialAudioBitrateHook.State.key(HEADSET));
        assertEquals("AA**FF", SpatialAudioBitrateHook.State.redactedKey(HEADSET));
        assertNull(SpatialAudioBitrateHook.State.key(new byte[5]));
        assertEquals("?", SpatialAudioBitrateHook.State.redactedKey(null));
    }
}
