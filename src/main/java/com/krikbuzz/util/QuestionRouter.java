package com.krikbuzz.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

// Sawal ko ek "query" me badalta hai. Yahan koi number nahi banta.
public final class QuestionRouter {

    public enum Intent {
        SCORE, TOP_SCORER, TOP_WICKET_TAKER, BATTER, BOWLER, SIXES, FOURS,
        EXTRAS, RUN_RATE, TARGET, BATTING_NOW, UNKNOWN
    }

    // player null = koi khaas player nahi, innings 0 = dono
    public record Query(Intent intent, String player, int innings) {}

    private static final Query UNKNOWN = new Query(Intent.UNKNOWN, null, 0);

    // ye data se jawab nahi ho sakta
    private static final Pattern UNSUPPORTED = Pattern.compile(
            "\\b(against|vs|versus|will|predict|why|should|best|last|previous|yesterday|career|weather|"
            + "powerplay|death)\\b|\\bover\\s*\\d|\\d+(st|nd|rd|th) over");

    private QuestionRouter() {}

    // AI ka reply: INTENT|player|innings
    public static Query parse(String reply) {
        String[] parts = reply.trim().split("\\|", -1);
        if (parts.length != 3) return null;
        try {
            Intent intent = Intent.valueOf(parts[0].trim().toUpperCase());
            String player = parts[1].trim();
            if (player.isEmpty() || player.equals("-")) player = null;
            int innings = Integer.parseInt(parts[2].trim());
            if (innings < 0 || innings > 2) return null;
            if (player == null && (intent == Intent.BATTER || intent == Intent.BOWLER)) return UNKNOWN;
            return new Query(intent, player, innings);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // AI available na ho to. Jaan-boojh kar strict: shak ho to UNKNOWN.
    public static Query byKeywords(String question, List<String> players) {
        String q = question.toLowerCase().replaceAll("[?.!]", "").trim();
        if (UNSUPPORTED.matcher(q).find()) return UNKNOWN;

        int innings = 0;
        if (q.matches(".*\\b(first|1st) innings\\b.*")) innings = 1;
        if (q.matches(".*\\b(second|2nd) innings\\b.*")) innings = 2;
        q = q.replaceAll("\\s*\\b(in )?(the )?(first|1st|second|2nd) innings\\b", "")
             .replaceAll("\\s*\\b(abhi tak|abhi|match me|so far|right now|now|in (this|the) (match|innings))\\b", "").trim();

        List<String> named = new ArrayList<>();
        for (String p : players) {
            if (q.matches(".*\\b" + p.toLowerCase() + "\\b.*")) named.add(p);
        }
        if (named.size() > 1) return UNKNOWN;
        if (named.size() == 1) {
            String p = named.getFirst();
            if (q.matches(".*\\b(wicket|wickets|bowl|bowled|bowling|conceded|economy)\\b.*")) return new Query(Intent.BOWLER, p, innings);
            if (q.matches(".*\\b(six|sixes)\\b.*")) return new Query(Intent.SIXES, p, innings);
            if (q.matches(".*\\b(four|fours)\\b.*")) return new Query(Intent.FOURS, p, innings);
            if (q.matches(".*\\b(runs|score|scored|balls|strike rate|out)\\b.*")) return new Query(Intent.BATTER, p, innings);
            return UNKNOWN;
        }

        Intent intent = Intent.UNKNOWN;
        if (q.matches("(what is |what's )?(the )?(current )?score")) intent = Intent.SCORE;
        else if (q.matches("(who is |who's )?(the )?(top|highest) (run )?scorer")) intent = Intent.TOP_SCORER;
        else if (q.matches("(who is |who's |who has )?(the )?(top wicket[- ]?taker|(taken )?(the )?most wickets)")) intent = Intent.TOP_WICKET_TAKER;
        else if (q.matches("how many sixes( (have been|were) hit)?")) intent = Intent.SIXES;
        else if (q.matches("how many fours( (have been|were) hit)?")) intent = Intent.FOURS;
        else if (q.matches("how many extras( (have been|were) (given|bowled))?")) intent = Intent.EXTRAS;
        else if (q.matches("(what is |what's )?(the )?(current )?run rate")) intent = Intent.RUN_RATE;
        else if (q.matches("(what is |what's )?(the )?target|how many runs (are )?(needed|required)( to win)?")) intent = Intent.TARGET;
        else if (q.matches("who is batting|who's batting")) intent = Intent.BATTING_NOW;
        // Hinglish
        if (q.matches("score (kya|kitna) (hai|h|hua hai|hua h)")) intent = Intent.SCORE;
        else if (q.matches("(top scorer kaun (hai|h)|sabse (zyada|jyada) runs? (kisne|kiske)( banaye| banaya)?( hain| hai| h)?)")) intent = Intent.TOP_SCORER;
        else if (q.matches("sabse (zyada|jyada) wickets? (kisne|kiske)( liye| liya)?( hain| hai| h)?")) intent = Intent.TOP_WICKET_TAKER;

        return intent == Intent.UNKNOWN ? UNKNOWN : new Query(intent, null, innings);
    }
}
