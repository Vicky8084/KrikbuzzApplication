package com.krikbuzz.util;

import static org.junit.jupiter.api.Assertions.*;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.ExtraType;
import java.util.List;
import org.junit.jupiter.api.Test;

class CricketRulesTest {

    private Ball ball(int runs, ExtraType type, boolean wicket) {
        Ball b = new Ball();
        b.setRuns(runs);
        b.setExtraType(type);
        b.setExtras(type == ExtraType.NONE ? 0 : 1);
        b.setWicket(wicket);
        return b;
    }

    @Test
    void wideAndNoBallAddRunsButNotBalls() {
        CricketRules.State s = CricketRules.replay(
                List.of(ball(0, ExtraType.WIDE, false), ball(2, ExtraType.NO_BALL, false)));
        assertEquals(4, s.runs());
        assertEquals(0, s.legalBalls());
    }

    @Test
    void oddRunsChangeStrike() {
        assertEquals(1, CricketRules.replay(List.of(ball(1, ExtraType.NONE, false))).striker());
    }

    @Test
    void wicketBringsNextBatter() {
        CricketRules.State s = CricketRules.replay(List.of(ball(0, ExtraType.NONE, true)));
        assertEquals(1, s.wickets());
        assertEquals(2, s.striker());
    }

    @Test
    void oversAndRunRate() {
        assertEquals("1.1", CricketRules.overs(7));
        assertEquals(8.0, CricketRules.runRate(8, 6));
    }

    @Test
    void inningsEnds() {
        assertTrue(CricketRules.isInningsOver(100, 10, 50, 0));
        assertTrue(CricketRules.isInningsOver(100, 2, 120, 0));
        assertTrue(CricketRules.isInningsOver(151, 2, 90, 151));
        assertFalse(CricketRules.isInningsOver(150, 2, 90, 151));
    }
}
