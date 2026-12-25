package com.krikbuzz.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import org.junit.jupiter.api.Test;

class CommentaryRulesTest {

    @Test
    void templateDescribesTheBall() {
        assertEquals("OUT! Ravi gets Aman.", CommentaryRules.template("Aman", "Ravi", 0, "NONE", true));
        assertTrue(CommentaryRules.template("Aman", "Ravi", 4, "NONE", false).startsWith("FOUR!"));
    }

    @Test
    void inventedFactsAreRejected() {
        Set<Integer> known = Set.of(1, 3, 57);
        assertTrue(CommentaryRules.isSafe("Quick single, the score moves to 57.", 1, false, known));
        assertFalse(CommentaryRules.isSafe("That is his 50 of the night!", 1, false, known));
        assertFalse(CommentaryRules.isSafe("Huge six into the stands!", 1, false, known));
        assertFalse(CommentaryRules.isSafe("Caught at long on!", 0, true, known));
    }
}
