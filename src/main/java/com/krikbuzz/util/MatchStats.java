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
            + "top scorer, a player's runs or wickets, fours, sixes, extras, run rate, target, "
            + "last four/six/wicket, this over and balls left.";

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
            case BOWLING_NOW -> bowlingNow(balls.getLast());
            case THIS_OVER -> thisOver(balls);
            case BALLS_LEFT -> ballsLeft(balls);
            case REQUIRED_RATE -> requiredRate(balls);
            case WIDES -> "Wides " + where + ": " + count(scope, b -> b.extraType().equals("WIDE")) + ".";
            case NO_BALLS -> "No-balls " + where + ": " + count(scope, b -> b.extraType().equals("NO_BALL")) + ".";
            case DOTS -> "Dot balls " + where + ": "
                    + count(scope, b -> b.runs() == 0 && b.extraType().equals("NONE")) + ".";
            case MOST_SIXES -> leader(scope, BallResponse::batter, b -> b.runs() == 6 ? 1 : 0,
                    "Most sixes " + where + ": %s with %d.", "No six has been hit yet.");
            case MOST_FOURS -> leader(scope, BallResponse::batter, b -> b.runs() == 4 ? 1 : 0,
                    "Most fours " + where + ": %s with %d.", "No four has been hit yet.");
            case STRIKE_RATE -> strikeRate(scope, name, where);
            case ECONOMY -> economy(scope, name, where);
            case LAST_BALL -> lastEvent(scope, name, b -> true, "ball", where);
            case LAST_FOUR -> lastEvent(scope, name, b -> b.runs() == 4, "four", where);
            case LAST_SIX -> lastEvent(scope, name, b -> b.runs() == 6, "six", where);
            case LAST_THREE -> lastEvent(scope, name, b -> b.runs() == 3, "three", where);
            case LAST_TWO -> lastEvent(scope, name, b -> b.runs() == 2, "two", where);
            case LAST_SINGLE -> lastEvent(scope, name, b -> b.runs() == 1, "single", where);
            case LAST_WICKET -> lastEvent(scope, name, BallResponse::wicket, "wicket", where);
            default -> REFUSAL;
        };
    }

    private static long count(List<BallResponse> balls, Predicate<BallResponse> match) {
        return balls.stream().filter(match).count();
    }

    // sabse nayi ball dhoondo jo shart poori kare
    private static String lastEvent(List<BallResponse> balls, String player, Predicate<BallResponse> match,
                                    String label, String where) {
        for (int i = balls.size() - 1; i >= 0; i--) {
            BallResponse b = balls.get(i);
            boolean samePlayer = player == null || b.batter().equals(player) || b.bowler().equals(player);
            if (!samePlayer || !match.test(b)) continue;
            String what = label.equals("ball") ? result(b) + ", " : "";
            return "Last " + label + (player == null ? "" : " involving " + player) + ": " + what
                    + b.batter() + " off " + b.bowler() + ", over " + b.over() + " ball " + b.ball()
                    + " of innings " + b.innings() + ".";
        }
        return "No " + label + (player == null ? "" : " involving " + player) + " " + where + " yet.";
    }

    private static String result(BallResponse b) {
        if (b.wicket()) return "WICKET";
        if (b.extraType().equals("WIDE")) return "wide";
        if (b.extraType().equals("NO_BALL")) return "no-ball";
        return b.runs() == 1 ? "1 run" : b.runs() + " runs";
    }

    private static String bowlingNow(BallResponse last) {
        boolean overDone = last.extraType().equals("NONE") && last.overs().endsWith(".0");
        return last.bowler() + (overDone ? " has just finished over " : " is bowling over ") + last.over() + ".";
    }

    private static String thisOver(List<BallResponse> balls) {
        BallResponse last = balls.getLast();
        List<BallResponse> over = balls.stream()
                .filter(b -> b.innings() == last.innings() && b.over() == last.over()).toList();
        return "Over " + last.over() + ": " + over.stream().mapToInt(b -> b.runs() + b.extras()).sum()
                + " runs, " + legalBalls(over) + " of 6 balls bowled.";
    }

    private static List<BallResponse> currentInnings(List<BallResponse> balls) {
        int innings = balls.getLast().innings();
        return balls.stream().filter(b -> b.innings() == innings).toList();
    }

    private static String ballsLeft(List<BallResponse> balls) {
        List<BallResponse> current = currentInnings(balls);
        BallResponse last = current.getLast();
        long left = 120 - legalBalls(current);
        boolean chased = last.target() > 0 && last.totalRuns() >= last.target();
        if (left <= 0 || last.totalWickets() >= 10 || chased) return "This innings is over.";
        return left + " balls (" + (left / 6) + "." + (left % 6) + " overs) are left in this innings.";
    }

    private static String requiredRate(List<BallResponse> balls) {
        List<BallResponse> current = currentInnings(balls);
        BallResponse last = current.getLast();
        if (last.innings() == 1) return "There is no required rate yet, the first innings is still going on.";
        long left = 120 - legalBalls(current);
        int need = last.target() - last.totalRuns();
        if (need <= 0 || left <= 0 || last.totalWickets() >= 10) return "The chase is over.";
        return "Required run rate: " + String.format(Locale.US, "%.2f", need * 6.0 / left)
                + " (" + need + " runs from " + left + " balls).";
    }

    private static String strikeRate(List<BallResponse> balls, String name, String where) {
        List<BallResponse> faced = balls.stream()
                .filter(b -> b.batter().equals(name) && !b.extraType().equals("WIDE")).toList();
        if (faced.isEmpty()) return name + " has not faced a ball " + where + ".";
        int runs = faced.stream().mapToInt(BallResponse::runs).sum();
        return name + "'s strike rate " + where + ": " + String.format(Locale.US, "%.2f", runs * 100.0 / faced.size())
                + " (" + runs + " runs from " + faced.size() + " balls).";
    }

    private static String economy(List<BallResponse> balls, String name, String where) {
        List<BallResponse> bowled = balls.stream().filter(b -> b.bowler().equals(name)).toList();
        long legal = legalBalls(bowled);
        if (legal == 0) return name + " has not bowled " + where + ".";
        int runs = bowled.stream().mapToInt(b -> b.runs() + b.extras()).sum();
        return name + "'s economy " + where + ": " + String.format(Locale.US, "%.2f", runs * 6.0 / legal)
                + " runs per over.";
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
