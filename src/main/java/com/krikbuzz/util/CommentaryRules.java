package com.krikbuzz.util;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CommentaryRules {

    // out kaise hua, ye data me nahi hai, isliye AI ye shabd nahi bol sakta
    private static final Pattern DISMISSAL = Pattern.compile("\\b(bowled|caught|catch|lbw|stumped|run out)\\b");
    // field aur shot ki detail bhi data me nahi hai
    private static final Pattern SHOT = Pattern.compile("\\b(edges?|gap|covers?|mid[- ]?(on|off|wicket)|long[- ](on|off)|square|sails)\\b");
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    private CommentaryRules() {}

    // turant wali line, bina AI ke
    public static String template(String batter, String bowler, int runs, String extraType, boolean wicket) {
        if (wicket) return "OUT! " + bowler + " gets " + batter + ".";
        if (extraType.equals("WIDE")) return "Wide from " + bowler + ".";
        if (extraType.equals("NO_BALL")) return "No-ball from " + bowler + ".";
        return switch (runs) {
            case 0 -> "Dot ball, " + bowler + " to " + batter + ".";
            case 1 -> batter + " takes a single off " + bowler + ".";
            case 4 -> "FOUR! " + batter + " finds the boundary off " + bowler + ".";
            case 6 -> "SIX! " + batter + " clears the rope off " + bowler + ".";
            default -> batter + " picks up " + runs + " runs off " + bowler + ".";
        };
    }

    // AI ki line ball ke data se match karti hai ya nahi
    public static boolean isSafe(String line, String batter, int runs, String extraType,
                                 boolean wicket, Set<Integer> knownNumbers) {
        if (line.isBlank() || line.length() > 200) return false;
        String text = line.toLowerCase();
        if (DISMISSAL.matcher(text).find() || SHOT.matcher(text).find()) return false;
        if (text.contains(batter.toLowerCase() + " bowls")) return false;          // batter bowl nahi karta
        if (!extraType.equals("WIDE") && text.matches(".*\\bwide\\b.*")) return false;
        if (runs != 6 && text.contains("over the rope")) return false;
        if (wicket && !text.matches(".*\\b(out|wicket|dismissed|gone)\\b.*")) return false;  // wicket chhupna nahi chahiye
        if (runs != 6 && text.matches(".*\\bsix\\b.*")) return false;
        if (runs != 4 && text.matches(".*\\b(four|boundary)\\b.*")) return false;
        if (!wicket && text.matches(".*\\b(wicket|dismissed|out!).*")) return false;
        Matcher numbers = NUMBER.matcher(text);
        while (numbers.find()) {
            if (numbers.group().length() > 4 || !knownNumbers.contains(Integer.parseInt(numbers.group()))) return false;
        }
        return true;
    }
}
