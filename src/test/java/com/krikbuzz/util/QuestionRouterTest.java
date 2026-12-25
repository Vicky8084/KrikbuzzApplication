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
    void unsureMeansUnknown() {
        assertEquals(QuestionRouter.Intent.UNKNOWN, route("Who will win?"));
        assertEquals(QuestionRouter.Intent.UNKNOWN, route("How many runs did Karan score against Yash?"));
        assertEquals(QuestionRouter.Intent.UNKNOWN, route("How many runs did Kohli score?"));
    }

    private QuestionRouter.Intent route(String question) {
        return QuestionRouter.byKeywords(question, players).intent();
    }
}
