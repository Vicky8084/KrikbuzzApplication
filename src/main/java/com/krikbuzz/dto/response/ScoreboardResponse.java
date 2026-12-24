package com.krikbuzz.dto.response;

public record ScoreboardResponse(String id, String teamA, String teamB, String status, int game, int innings,
                                 String battingTeam, int runs, int wickets, String overs, double runRate,
                                 int target, String striker, String nonStriker, long lastSeq) {}
