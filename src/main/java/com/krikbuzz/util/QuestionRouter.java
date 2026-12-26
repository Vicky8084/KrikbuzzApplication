package com.krikbuzz.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

// Sawal ko ek "query" me badalta hai. Yahan koi number nahi banta.
public final class QuestionRouter {

    public enum Intent {
        SCORE, TOP_SCORER, TOP_WICKET_TAKER, BATTER, BOWLER, SIXES, FOURS,
        EXTRAS, RUN_RATE, TARGET, BATTING_NOW, BOWLING_NOW, THIS_OVER, BALLS_LEFT, REQUIRED_RATE,
        WIDES, NO_BALLS, DOTS, MOST_SIXES, MOST_FOURS, STRIKE_RATE, ECONOMY,
        LAST_BALL, LAST_FOUR, LAST_SIX, LAST_THREE, LAST_TWO, LAST_SINGLE, LAST_WICKET, UNKNOWN;

        // "aakhri baar kab hua" wale sawal
        public boolean isLast() {
            return name().startsWith("LAST_");
        }
    }

    // player null = koi khaas player nahi, innings 0 = dono
    public record Query(Intent intent, String player, int innings) {}

    private static final Query UNKNOWN = new Query(Intent.UNKNOWN, null, 0);

    // ye data se jawab nahi ho sakta
    private static final Pattern UNSUPPORTED = Pattern.compile(
            "\\b(against|vs|versus|will|predict|why|should|best|last|previous|yesterday|career|weather|"
            + "powerplay|death)\\b|\\bover\\s*\\d|\\d+(st|nd|rd|th) over");

    private static final String LAST_WORD = "(last|lst|latest|aakhri|akhri|aakhiri|pichla|pichhla)";

    // "last 2 over", "last over", "pichle match" jaise sawal hum nahi samajhte
    private static final Pattern NOT_A_LAST_EVENT = Pattern.compile(
            "\\b" + LAST_WORD + " (\\S+ )?overs?\\b|\\b(last|previous|pichl\\w+) match\\b");

    // "last six kisne mara" me event ke alawa sirf ye shabd ho sakte hain
    private static final Set<String> FILLERS = Set.of(("who hit hits scored scorer took taken was is when in which "
            + "over did the a an ball came got happened happen what on of by off from at batter batsman bowler match this "
            + "innings first second 1st 2nd kisne kisney kab kis kaun kon konsa konse kaunse kaunsa kya se me mein mai "
            + "maara mara maare mare laga lagaya lagaye lagi aaya aya aaye gaya gaye gira hua huaa tha thi hai h ke "
            + "ki ka kiska liya sabse tell out wicket bana bane banaya banaye").split(" "));

    private static final String HAI = "( (hai|h|hain))?";

    // bina player wale aam sawal (English aur Hinglish)
    private static final Map<Intent, Pattern> PATTERNS = Map.ofEntries(
            Map.entry(Intent.SCORE, pattern("((what (is|was) )?(current )?(score|scoreboard|score card))"
                    + "|score (kya|kitna)( hua)?" + HAI
                    + "|kitne runs? (hue|bane|huye)" + HAI
                    + "|how many runs( (have been|are))? scored"
                    + "|how many wickets( (have|are))?( (fallen|down|gone))?"
                    + "|(kitne wickets? gire|wickets? kitne gire)" + HAI)),
            Map.entry(Intent.TOP_SCORER, pattern("(who is )?(top|highest) (run )?(scorer|score|getter)( (kaun|kon))?" + HAI
                    + "|who (has )?(scored |made |got )?most runs"
                    + "|sabse (zyada|jyada) runs? (kisne|kiske|kis ne)( (banaye|banaya))?" + HAI)),
            Map.entry(Intent.TOP_WICKET_TAKER, pattern("(who is )?(top|highest|leading) wicket[- ]?taker( (kaun|kon))?" + HAI
                    + "|who (has )?((taken|got) )?most wickets"
                    + "|sabse (zyada|jyada) wickets? (kisne|kiske|kis ne)( (liye|liya))?" + HAI)),
            Map.entry(Intent.SIXES, pattern("(how many|total) (six|sixes|sixers)( (have been |were |are )?(hit|scored))?"
                    + "|kitne (six|sixes|chakke|chhakke)( (lage|maare))?" + HAI)),
            Map.entry(Intent.FOURS, pattern("(how many|total) (four|fours|boundaries)( (have been |were |are )?(hit|scored))?"
                    + "|kitne (four|fours|chauke)( (lage|maare))?" + HAI)),
            Map.entry(Intent.EXTRAS, pattern("((how many|total) )?extras( (have been |were |are )?(given|bowled))?"
                    + "|kitne extras?( (diye|gaye))?" + HAI)),
            Map.entry(Intent.RUN_RATE, pattern("(what is )?(current )?run ?rate( (kya|kitna))?" + HAI)),
            Map.entry(Intent.TARGET, pattern("(what is )?target( (kya|kitna))?" + HAI
                    + "|how many runs (are )?(needed|required)( to win)?"
                    + "|(jeetne ke liye )?kitne runs? chahiye" + HAI)),
            Map.entry(Intent.BATTING_NOW, pattern("who is (batting|on strike)"
                    + "|(kaun|kon) (batting|bat) kar (raha|rahe)" + HAI)),
            Map.entry(Intent.BOWLING_NOW, pattern("who is bowling"
                    + "|(kaun|kon) (bowling|bowl) kar (raha|rahe)" + HAI
                    + "|bowler (kaun|kon)" + HAI)),
            Map.entry(Intent.THIS_OVER, pattern("(how many )?runs( (have been )?(scored|came))? (in )?this over"
                    + "|(is|iss|this) over (me |mein )?kitne runs?( (bane|aaye|hue|huye))?" + HAI)),
            Map.entry(Intent.BALLS_LEFT, pattern("how many (overs|balls) (are )?(left|remaining)"
                    + "|(overs|balls) (left|remaining)"
                    + "|kitne (over|overs) (bache|baki|baaki)( (hai|h|hain))?"
                    + "|kitni (ball|balls) (bachi|baki|baaki)( (hai|h|hain))?")),
            Map.entry(Intent.REQUIRED_RATE, pattern("(what is )?required( run)? ?rate( (kya|kitna))?" + HAI)),
            Map.entry(Intent.WIDES, pattern("(how many|total) wides?( (balls? )?(have been |were )?(bowled|given))?"
                    + "|kitne wides?( (ball|diye|gaye|hue))?" + HAI)),
            Map.entry(Intent.NO_BALLS, pattern("(how many|total) no[- ]?balls?( (have been |were )?(bowled|given))?"
                    + "|kitne no[- ]?balls?( (diye|gaye|hue))?" + HAI)),
            Map.entry(Intent.DOTS, pattern("(how many|total) dot( ?balls?)?( (have been |were )?bowled)?"
                    + "|kitne dot( balls?)?( (gaye|hue|dale))?" + HAI)),
            Map.entry(Intent.MOST_SIXES, pattern("who (has )?(hit )?most (six|sixes)"
                    + "|sabse (zyada|jyada) (six|sixes|chakke|chhakke) (kisne|kiske)( (maare|mare|lagaye))?" + HAI)),
            Map.entry(Intent.MOST_FOURS, pattern("who (has )?(hit )?most (fours|boundaries)"
                    + "|sabse (zyada|jyada) (four|fours|chauke) (kisne|kiske)( (maare|mare|lagaye))?" + HAI)));

    // "last four kisne mara", "when was the last six" jaise sawal. null = ye last wala sawal nahi
    private static Query lastEvent(String q, List<String> players) {
        if (!q.matches(".*\\b" + LAST_WORD + "\\b.*") || NOT_A_LAST_EVENT.matcher(q).find()) return null;

        String text = q.replaceAll("\\b(four|chauka|chouka|boundary|4)( runs?)?\\b", " FOUR ")
                .replaceAll("\\b(six|sixer|chakka|chhakka|6)( runs?)?\\b", " SIX ")
                .replaceAll("\\b(3|three|teen)( runs?)?\\b|\\btriple\\b", " THREE ")
                .replaceAll("\\b(2|two)( runs?)?\\b|\\bdo runs?\\b|\\bdouble\\b", " TWO ")
                .replaceAll("\\b(1|one|ek) runs?\\b|\\bsingle\\b", " ONE ");

        Intent intent = null;
        String player = null;
        for (String word : text.trim().split("\\s+")) {
            Intent event = switch (word) {
                case "FOUR" -> Intent.LAST_FOUR;
                case "SIX" -> Intent.LAST_SIX;
                case "THREE" -> Intent.LAST_THREE;
                case "TWO" -> Intent.LAST_TWO;
                case "ONE" -> Intent.LAST_SINGLE;
                default -> null;
            };
            if (event != null) {
                if (intent != null) return UNKNOWN;     // do event ek saath: samajh nahi aaya
                intent = event;
                continue;
            }
            String name = players.stream().filter(p -> word.equals(p.toLowerCase()) || word.equals(p.toLowerCase() + "'s"))
                    .findFirst().orElse(null);
            if (name != null && player == null) player = name;
            else if (!word.matches(LAST_WORD) && !FILLERS.contains(word)) return UNKNOWN;
        }
        if (intent == null) {
            if (q.matches(".*\\b(wicket|out)\\b.*")) intent = Intent.LAST_WICKET;
            else if (q.matches(".*\\bball\\b.*")) intent = Intent.LAST_BALL;
            else return UNKNOWN;
        }
        int innings = 0;
        if (q.matches(".*\\b(first|1st) innings\\b.*")) innings = 1;
        if (q.matches(".*\\b(second|2nd) innings\\b.*")) innings = 2;
        return new Query(intent, player, innings);
    }

    private static Pattern pattern(String regex) {
        return Pattern.compile(regex);
    }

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
            if (player == null && (intent == Intent.BATTER || intent == Intent.BOWLER
                    || intent == Intent.STRIKE_RATE || intent == Intent.ECONOMY)) return UNKNOWN;
            return new Query(intent, player, innings);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // AI available na ho to. Jaan-boojh kar strict: shak ho to UNKNOWN.
    public static Query byKeywords(String question, List<String> players) {
        String q = question.toLowerCase()
                .replace("what's", "what is").replace("who's", "who is")
                .replaceAll("[?.!,]", "").trim();
        Query last = lastEvent(q, players);
        if (last != null) return last;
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
            if (q.matches(".*\\beconomy\\b.*")) return new Query(Intent.ECONOMY, p, innings);
            if (q.matches(".*\\bstrike ?rate\\b.*")) return new Query(Intent.STRIKE_RATE, p, innings);
            if (q.matches(".*\\b(wicket|wickets|bowl|bowled|bowling|conceded)\\b.*")) return new Query(Intent.BOWLER, p, innings);
            if (q.matches(".*\\b(six|sixes)\\b.*")) return new Query(Intent.SIXES, p, innings);
            if (q.matches(".*\\b(four|fours)\\b.*")) return new Query(Intent.FOURS, p, innings);
            if (q.matches(".*\\b(runs|score|scored|balls|out)\\b.*")) return new Query(Intent.BATTER, p, innings);
            return UNKNOWN;
        }

        // bina matlab wale shabd hatao, taaki pattern chhote rahein
        q = q.replaceAll("\\b(please|tell me|can you|the|of (this |the )?(match|innings)|till now)\\b", " ")
             .replaceAll("\\s+", " ").trim();

        Intent intent = Intent.UNKNOWN;
        for (Map.Entry<Intent, Pattern> entry : PATTERNS.entrySet()) {
            if (entry.getValue().matcher(q).matches()) {      // poora sawal match hona chahiye
                intent = entry.getKey();
                break;
            }
        }
        return intent == Intent.UNKNOWN ? UNKNOWN : new Query(intent, null, innings);
    }
}
