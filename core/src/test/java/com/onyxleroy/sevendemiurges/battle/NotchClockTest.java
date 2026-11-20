package com.onyxleroy.sevendemiurges.battle;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotchClockTest {

    private NotchClock clock() {
        return new NotchClock(new BattleConfig(7, 0.5f, 0.2f, 0.5f));
    }

    @Test
    void startsOnFirstNotch() {
        NotchClock clock = clock();

        assertEquals(1, clock.getNotch());
        assertEquals(0f, clock.getTime());
        assertFalse(clock.isFinished());
    }

    @Test
    void reportsEachNotchCrossed() {
        NotchClock clock = clock();

        assertEquals(List.of(1), clock.advance(0.1f));
        assertEquals(List.of(2), clock.advance(0.45f));
        assertEquals(2, clock.getNotch());
    }

    @Test
    void catchesUpAfterAFrameDrop() {
        NotchClock clock = clock();

        assertEquals(List.of(1, 2, 3), clock.advance(1.1f));
        assertEquals(3, clock.getNotch());
    }

    @Test
    void finishesAfterTurnDuration() {
        NotchClock clock = clock();

        clock.advance(3.6f);

        assertTrue(clock.isFinished());
        assertEquals(7, clock.getNotch());
    }

    @Test
    void resetReturnsToStart() {
        NotchClock clock = clock();
        clock.advance(2f);

        clock.reset();

        assertEquals(0f, clock.getTime());
        assertEquals(1, clock.getNotch());
        assertFalse(clock.isFinished());
    }
}
