package com.krikbuzz.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PredictionRulesTest {

    @Test
    void bucketEdges() {
        assertEquals("0-5", PredictionRules.bucketFor(5));
        assertEquals("6-10", PredictionRules.bucketFor(6));
        assertEquals("6-10", PredictionRules.bucketFor(10));
        assertEquals("11+", PredictionRules.bucketFor(11));
    }

    @Test
    void scoring() {
        assertEquals(10, PredictionRules.points("6-10", 8));
        assertEquals(3, PredictionRules.points("0-5", 8));
        assertEquals(0, PredictionRules.points("0-5", 14));
    }
}
