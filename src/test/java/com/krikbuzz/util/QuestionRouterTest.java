package com.krikbuzz.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class QuestionRouterTest {

    private final List<String> players = List.of("Aarav", "Karan", "Yash");

    @Test
    void understandsSimpleQuestions() {
        assertEquals(QuestionRouter.Intent.TOP_SCORER, route("Who is the top scorer?"));
        assertEquals(QuestionRouter.Intent.BATTER, route("How many runs has Karan scored?"));
        assertEquals(QuestionRouter.Intent.TOP_WICKET_TAKER, route("Abhi tak sabse zyada wicket kisne liye?"));
    }

    @Test
    void understandsOtherWordingsWithoutAi() {
        assertEquals(QuestionRouter.Intent.SCORE, route("How many wickets have fallen?"));
        assertEquals(QuestionRouter.Intent.TOP_SCORER, route("Who has scored the most runs?"));
        assertEquals(QuestionRouter.Intent.SIXES, route("Tell me how many sixes were hit in this match"));
        assertEquals(QuestionRouter.Intent.TARGET, route("Jeetne ke liye kitne run chahiye?"));
        assertEquals(QuestionRouter.Intent.BATTING_NOW, route("Who's batting?"));
    }

    @Test
    void understandsLastEventQuestions() {
        assertEquals(QuestionRouter.Intent.LAST_SIX, route("Who hit the last six?"));
        assertEquals(QuestionRouter.Intent.LAST_FOUR, route("Last 4 kis over me laga tha?"));
        assertEquals(QuestionRouter.Intent.LAST_TWO, route("When was the last 2 runs?"));
        assertEquals(QuestionRouter.Intent.LAST_WICKET, route("Aakhri wicket kab gira?"));
        assertEquals(QuestionRouter.Intent.UNKNOWN, route("How many runs in the last 2 overs?"));
        assertEquals(QuestionRouter.Intent.UNKNOWN, route("Who hit the last six in the last match?"));
    }

    @Test
    void unsureMeansUnknown() {
        assertEquals(QuestionRouter.Intent.UNKNOWN, route("Who will win?"));
        assertEquals(QuestionRouter.Intent.UNKNOWN, route("How many runs did Karan score against Yash?"));
        assertEquals(QuestionRouter.Intent.UNKNOWN, route("How many runs did Kohli score?"));
    }

    private QuestionRouter.Intent route(String question) {
        return QuestionRouter.byKeywords(question, players).intent();
    }
}
