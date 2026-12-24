package com.krikbuzz.util;

import java.util.List;

public final class PredictionRules {

    // order zaroori hai: "paas wala bucket" isi se pata chalta hai
    public static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    public static String bucketFor(int runs) {
        if (runs <= 5) return "0-5";
        if (runs <= 10) return "6-10";
        return "11+";
    }

    // sahi bucket = 10, bagal wala = 3, warna 0
    public static int points(String predicted, int runs) {
        int gap = Math.abs(BUCKETS.indexOf(predicted) - BUCKETS.indexOf(bucketFor(runs)));
        if (gap == 0) return 10;
        if (gap == 1) return 3;
        return 0;
    }

    private PredictionRules() {}
}
