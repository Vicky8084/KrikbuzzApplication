package com.krikbuzz.util;

import java.util.List;

// Kalpanik teams
public final class Teams {

    public static final String TEAM_A = "Patna Panthers";
    public static final String TEAM_B = "Mumbai Mariners";

    private static final List<String> A_PLAYERS = List.of("Aarav", "Vivaan", "Aditya", "Ishaan", "Kabir",
            "Rohan", "Arjun", "Dev", "Yash", "Nikhil", "Sahil");
    private static final List<String> B_PLAYERS = List.of("Rahul", "Karan", "Manav", "Tarun", "Varun",
            "Harsh", "Mohit", "Ankit", "Deepak", "Suraj", "Imran");

    public static List<String> batters(int innings) { return innings == 1 ? A_PLAYERS : B_PLAYERS; }
    public static List<String> bowlers(int innings) { return innings == 1 ? B_PLAYERS : A_PLAYERS; }

    private Teams() {}
}
