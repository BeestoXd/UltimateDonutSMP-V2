package com.bx.ultimateDonutSmp2.managers;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandoffTrackerTest {

    private static final UUID PLAYER = UUID.randomUUID();

    @Test
    void savesWaitUntilTheOldServerReports() {
        HandoffTracker tracker = new HandoffTracker();
        tracker.begin(PLAYER, 1_000L, 10_000L);

        assertTrue(tracker.savesPaused(PLAYER, 2_000L));
        assertTrue(tracker.markSaved(PLAYER, 3_000L));
        assertFalse(tracker.savesPaused(PLAYER, 3_001L), "the row is final once the old server saved it");
    }

    @Test
    void theRowIsReadAgainExactlyOnce() {
        HandoffTracker tracker = new HandoffTracker();
        tracker.begin(PLAYER, 0L, 10_000L);

        assertFalse(tracker.takeSaved(PLAYER), "nothing to read before the old server saved");
        tracker.markSaved(PLAYER, 500L);
        assertTrue(tracker.takeSaved(PLAYER));
        assertFalse(tracker.takeSaved(PLAYER));
    }

    @Test
    void aServerThatNeverReportsStopsHoldingSavesBack() {
        HandoffTracker tracker = new HandoffTracker();
        tracker.begin(PLAYER, 0L, 10_000L);

        assertTrue(tracker.savesPaused(PLAYER, 9_999L));
        assertFalse(tracker.savesPaused(PLAYER, 10_000L));
    }

    @Test
    void aSaveForSomeoneWhoWasNotArrivingIsIgnored() {
        HandoffTracker tracker = new HandoffTracker();

        assertFalse(tracker.markSaved(PLAYER, 0L));
        assertFalse(tracker.takeSaved(PLAYER));
    }

    @Test
    void aSaveLongAfterTheArrivalIsIgnored() {
        HandoffTracker tracker = new HandoffTracker();
        tracker.begin(PLAYER, 0L, 10_000L);

        assertFalse(tracker.markSaved(PLAYER, HandoffTracker.FORGET_AFTER_MILLIS + 1L));
        assertFalse(tracker.takeSaved(PLAYER));
    }

    @Test
    void leavingForgetsTheArrival() {
        HandoffTracker tracker = new HandoffTracker();
        tracker.begin(PLAYER, 0L, 10_000L);
        tracker.forget(PLAYER);

        assertFalse(tracker.savesPaused(PLAYER, 1L));
    }
}
