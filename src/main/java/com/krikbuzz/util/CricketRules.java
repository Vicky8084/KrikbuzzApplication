package com.krikbuzz.util;

import com.krikbuzz.entity.Ball;
import java.util.List;

// Sirf cricket ke rules. Na database, na HTTP, isliye test karna aasaan.
public final class CricketRules {

    private static final int MAX_LEGAL_BALLS = 120;   // 20 overs
    private static final int MAX_WICKETS = 10;

    // striker aur nonStriker = batting list me player ka number (0 se shuru)
    public record State(int runs, int wickets, int legalBalls, int striker, int nonStriker) {}

    private CricketRules() {}

    // innings ki balls ko shuru se dobara chalakar abhi ki state nikalta hai
    public static State replay(List<Ball> balls) {
        int runs = 0, wickets = 0, legal = 0;
        int striker = 0, nonStriker = 1, nextBatter = 2;

        for (Ball ball : balls) {
            runs += ball.getRuns() + ball.getExtras();
            if (ball.isLegal()) legal++;

            if (ball.isWicket()) {
                wickets++;
                striker = nextBatter++;
            } else if (ball.getRuns() % 2 == 1) {       // 1 ya 3 run: strike badlo
                int temp = striker; striker = nonStriker; nonStriker = temp;
            }

            if (ball.isLegal() && legal % 6 == 0) {     // over khatam: strike badlo
                int temp = striker; striker = nonStriker; nonStriker = temp;
            }
        }
        return new State(runs, wickets, legal, striker, nonStriker);
    }

    public static boolean isInningsOver(int runs, int wickets, int legalBalls, int target) {
        boolean allOut = wickets >= MAX_WICKETS;
        boolean oversDone = legalBalls >= MAX_LEGAL_BALLS;
        boolean chased = target > 0 && runs >= target;
        return allOut || oversDone || chased;
    }

    public static String overs(int legalBalls) {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public static double runRate(int runs, int legalBalls) {
        if (legalBalls == 0) return 0;
        return Math.round(runs * 600.0 / legalBalls) / 100.0;
    }
}
