package com.krikbuzz.util;

import com.krikbuzz.dto.response.BallResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

// Har number yahin Java me stored balls se ginta hai. AI kabhi number nahi banata.
public final class MatchStats {

    public static final String REFUSAL = "I can only answer from this match's ball-by-ball data: score, "
            + "top scorer, a player's runs or wickets, fours, sixes, extras, run rate and target.";

    private MatchStats() {}

    // balls = current match ki saari balls, order me
    public static String answer(QuestionRouter.Query query, List<BallResponse> balls) {
        if (query.intent() == QuestionRouter.Intent.UNKNOWN) return REFUSAL;

        String player = null;
        if (query.player() != null) {
            player = findPlayer(query.player());
            if (player == null) return "I have no data about " + query.player() + " in this match.";
        }
        if (balls.isEmpty()) return "The match has not started yet.";

        int innings = query.innings();
        List<BallResponse> scope = balls.stream().filter(b -> innings == 0 || b.innings() == innings).toList();
        if (scope.isEmpty()) return "That innings has not started yet.";
        String where = innings == 0 ? "in this match" : "in innings " + innings;
        String name = player;

        return switch (query.intent()) {
            case SCORE -> perInnings(scope, MatchStats::score);
            case RUN_RATE -> perInnings(scope, MatchStats::runRate);
            case TARGET -> target(balls);
            case TOP_SCORER -> leader(scope, BallResponse::batter, b -> b.runs(),
                    "Top scorer " + where + ": %s with %d runs.", "No batter has scored a run yet.");
            case TOP_WICKET_TAKER -> leader(scope, BallResponse::bowler, b -> b.wicket() ? 1 : 0,
                    "Most wickets " + where + ": %s with %d.", "No wicket has fallen yet.");
            case BATTER -> batter(scope, name, where);
            case BOWLER -> bowler(scope, name, where);
            case SIXES -> boundaries(scope, name, 6, "sixes", where);
            case FOURS -> boundaries(scope, name, 4, "fours", where);
            case EXTRAS -> "Extras " + where + ": " + scope.stream().mapToInt(BallResponse::extras).sum() + ".";
            default -> REFUSAL;
        };
    }

    private static String findPlayer(String name) {
        for (int innings = 1; innings <= 2; innings++) {
            for (String p : Teams.batters(innings)) {
                if (p.equalsIgnoreCase(name)) return p;
            }
        }
        return null;
    }

    private static String team(int innings) {
        return innings == 1 ? Teams.TEAM_A : Teams.TEAM_B;
    }

    private static String perInnings(List<BallResponse> balls, java.util.function.Function<List<BallResponse>, String> text) {
        return balls.stream()
                .collect(Collectors.groupingBy(BallResponse::innings, LinkedHashMap::new, Collectors.toList()))
                .values().stream().map(text).collect(Collectors.joining(" "));
    }

    private static String score(List<BallResponse> innings) {
        BallResponse last = innings.getLast();
        return team(last.innings()) + ": " + last.totalRuns() + "/" + last.totalWickets()
                + " in " + last.overs() + " overs.";
    }

    private static String runRate(List<BallResponse> innings) {
        BallResponse last = innings.getLast();
        long legal = legalBalls(innings);
        double rate = legal == 0 ? 0 : last.totalRuns() * 6.0 / legal;
        return team(last.innings()) + " run rate: " + String.format(Locale.US, "%.2f", rate) + ".";
    }

    private static long legalBalls(List<BallResponse> balls) {
        return balls.stream().filter(b -> b.extraType().equals("NONE")).count();
    }

    private static String target(List<BallResponse> balls) {
        List<BallResponse> chase = balls.stream().filter(b -> b.innings() == 2).toList();
        if (chase.isEmpty()) return "There is no target yet, the first innings is still going on.";
        BallResponse last = chase.getLast();
        long legal = legalBalls(chase);
        int need = last.target() - last.totalRuns();
        if (need <= 0) return Teams.TEAM_B + " have reached the target of " + last.target() + ".";
        if (legal >= 120 || last.totalWickets() >= 10) {
            return "The innings is over. " + Teams.TEAM_B + " finished " + need + " short of the target of " + last.target() + ".";
        }
        return "Target " + last.target() + ": " + Teams.TEAM_B + " need " + need + " runs from " + (120 - legal) + " balls.";
    }

    private static String leader(List<BallResponse> balls, java.util.function.Function<BallResponse, String> who,
                                 java.util.function.ToIntFunction<BallResponse> value, String found, String none) {
        Map<String, Integer> totals = new LinkedHashMap<>();
        balls.forEach(b -> totals.merge(who.apply(b), value.applyAsInt(b), Integer::sum));
        int best = totals.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        if (best == 0) return none;
        String names = totals.entrySet().stream().filter(e -> e.getValue() == best)
                .map(Map.Entry::getKey).collect(Collectors.joining(" and "));
        return String.format(found, names, best);
    }

    private static String batter(List<BallResponse> balls, String name, String where) {
        List<BallResponse> faced = balls.stream().filter(b -> b.batter().equals(name)).toList();
        if (faced.isEmpty()) return name + " has not faced a ball " + where + ".";
        int runs = faced.stream().mapToInt(BallResponse::runs).sum();
        long ballsFaced = faced.stream().filter(b -> !b.extraType().equals("WIDE")).count();
        boolean out = faced.stream().anyMatch(BallResponse::wicket);
        return name + " has " + runs + " runs from " + ballsFaced + " balls " + where
                + (out ? " and is out." : " and is not out.");
    }

    private static String bowler(List<BallResponse> balls, String name, String where) {
        List<BallResponse> bowled = balls.stream().filter(b -> b.bowler().equals(name)).toList();
        if (bowled.isEmpty()) return name + " has not bowled " + where + ".";
        long wickets = bowled.stream().filter(BallResponse::wicket).count();
        int runs = bowled.stream().mapToInt(b -> b.runs() + b.extras()).sum();
        long legal = legalBalls(bowled);
        return name + " has " + wickets + " wickets for " + runs + " runs from "
                + (legal / 6) + "." + (legal % 6) + " overs " + where + ".";
    }

    private static String boundaries(List<BallResponse> balls, String name, int runs, String label, String where) {
        Predicate<BallResponse> hit = b -> b.runs() == runs && (name == null || b.batter().equals(name));
        long count = balls.stream().filter(hit).count();
        return (name == null ? "Total " + label : name + "'s " + label) + " " + where + ": " + count + ".";
    }
}
