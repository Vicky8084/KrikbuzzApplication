package com.krikbuzz.repository;

import com.krikbuzz.entity.Ball;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BallRepository extends JpaRepository<Ball, Long> {

    // aakhri ball = current score
    Optional<Ball> findTopByMatchIdOrderBySeqDesc(String matchId);

    // reconnect: seq ke baad wali saari balls, order me
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(String matchId, long seq);

    // ek innings ki saari balls
    List<Ball> findByMatchIdAndGameNoAndInningsOrderBySeqAsc(String matchId, int gameNo, int innings);
}
