package xyz.melodylsp.codec.system;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class SpatialContentMonitorTest {
    private static final long HOLD = SpatialContentMonitor.Gate.PLAIN_HOLD_MS;
    private final SpatialContentMonitor.Gate gate = new SpatialContentMonitor.Gate();

    @Test
    public void plainMusicNeverCountsAsSpatial() {
        assertEquals(0L, gate.update(false, true, 1_000L));
        assertFalse(gate.isSpatial());
    }

    @Test
    public void spatialContentCountsAtOnceEvenNextToPlainPlayers() {
        assertEquals(0L, gate.update(true, true, 1_000L));
        assertTrue(gate.isSpatial());
    }

    @Test
    public void plainMusicTakesOverOnlyAfterTheHold() {
        gate.update(true, false, 0L);
        assertEquals(HOLD, gate.update(false, true, 1_000L));
        assertTrue(gate.isSpatial());
        assertEquals(1L, gate.update(false, true, 1_000L + HOLD - 1L));
        assertTrue(gate.isSpatial());
        assertEquals(0L, gate.update(false, true, 1_000L + HOLD));
        assertFalse(gate.isSpatial());
    }

    @Test
    public void newSpatialPlayerReportedAsPlainFirstDoesNotFlap() {
        gate.update(true, false, 0L);
        gate.update(false, true, 1_000L);
        gate.update(true, false, 1_200L);
        assertTrue(gate.isSpatial());
        // The hold starts over for the next plain track.
        assertEquals(HOLD, gate.update(false, true, 60_000L));
    }

    @Test
    public void pauseKeepsTheLastAnswerAndRestartsTheHold() {
        gate.update(true, false, 0L);
        gate.update(false, true, 1_000L);
        assertEquals(0L, gate.update(false, false, 2_000L));
        assertTrue(gate.isSpatial());
        assertEquals(HOLD, gate.update(false, true, 600_000L));
        assertTrue(gate.isSpatial());
    }

    @Test
    public void resetForgetsSpatialContent() {
        gate.update(true, false, 0L);
        gate.reset();
        assertFalse(gate.isSpatial());
    }
}
