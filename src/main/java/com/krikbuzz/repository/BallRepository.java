package com.krikbuzz.repository;

import com.krikbuzz.entity.Ball;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface BallRepository extends JpaRepository<Ball, Long> {

    // aakhri ball = current score
    Optional<Ball> findTopByMatchIdOrderBySeqDesc(String matchId);

    // reconnect: seq ke baad wali saari balls, order me
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long seq);

    // ek innings ki saari balls
    List<Ball> findByMatchIdAndGameNoAndInningsOrderBySeqAsc(String matchId, int gameNo, int innings);

    @Modifying
    @Transactional
    @Query("update Ball b set b.commentary = :text where b.matchId = :matchId and b.seq = :seq")
    void saveCommentary(@Param("matchId") String matchId, @Param("seq") long seq, @Param("text") String text);

    // purane games ki balls hatao
    @Modifying
    @Transactional
    @Query("delete from Ball b where b.matchId = :matchId and b.gameNo < :gameNo")
    void deleteOldGames(@Param("matchId") String matchId, @Param("gameNo") int gameNo);
}
