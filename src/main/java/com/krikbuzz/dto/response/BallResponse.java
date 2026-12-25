package com.krikbuzz.dto.response;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.util.CommentaryRules;
import com.krikbuzz.util.CricketRules;

// Ek ball ka JSON. REST aur WebSocket dono yahi bhejenge.
public record BallResponse(String type, long seq, String matchId, int game, int innings, int over, int ball,
                           String batter, String bowler, int runs, int extras, String extraType, boolean wicket,
                           int totalRuns, int totalWickets, String overs, int target,
                           String commentary) {

    public static BallResponse from(Ball b) {
        return new BallResponse("ball", b.getSeq(), b.getMatchId(), b.getGameNo(), b.getInnings(),
                b.getOverNo(), b.getBallNo(), b.getBatter(), b.getBowler(), b.getRuns(), b.getExtras(),
                b.getExtraType().name(), b.isWicket(), b.getTotalRuns(), b.getTotalWickets(),
                CricketRules.overs(b.getLegalBalls()), b.getTarget(),
                b.getCommentary() != null ? b.getCommentary()
                        : CommentaryRules.template(b.getBatter(), b.getBowler(), b.getRuns(),
                                b.getExtraType().name(), b.isWicket()));
    }
}
