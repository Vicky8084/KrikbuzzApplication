package com.krikbuzz.util;

import static org.junit.jupiter.api.Assertions.*;

import com.krikbuzz.dto.response.BallResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

class MatchStatsTest {

    private final List<BallResponse> balls = List.of(ball(1, "Aarav", 4, false, 4), ball(2, "Aarav", 6, false, 10),
            ball(3, "Vivaan", 0, true, 10));

    @Test
    void numbersComeFromStoredBalls() {
        assertEquals("Top scorer in this match: Aarav with 10 runs.", ask(QuestionRouter.Intent.TOP_SCORER, null));
        assertEquals("Aarav has 10 runs from 2 balls in this match and is not out.", ask(QuestionRouter.Intent.BATTER, "aarav"));
    }

    @Test
    void findsTheLatestMatchingBall() {
        assertEquals("Last six: Aarav off Mohit, over 1 ball 2 of innings 1.", ask(QuestionRouter.Intent.LAST_SIX, null));
        assertEquals("No two in this match yet.", ask(QuestionRouter.Intent.LAST_TWO, null));
    }

    @Test
    void refusesWhatDataCannotAnswer() {
        assertEquals(MatchStats.REFUSAL, ask(QuestionRouter.Intent.UNKNOWN, null));
        assertEquals("I have no data about Kohli in this match.", ask(QuestionRouter.Intent.BATTER, "Kohli"));
    }

    private String ask(QuestionRouter.Intent intent, String player) {
        return MatchStats.answer(new QuestionRouter.Query(intent, player, 0), balls);
    }

    private static BallResponse ball(int n, String batter, int runs, boolean wicket, int total) {
        return new BallResponse("ball", n, "demo", 1, 1, 1, n, batter, "Mohit", runs, 0, "NONE",
                wicket, total, wicket ? 1 : 0, "0." + n, 0, "");
    }
}
