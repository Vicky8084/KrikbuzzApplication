package com.krikbuzz.dto.response;

public record LeaderboardRow(Long userId, String name, Long points, Long predictions) {}
