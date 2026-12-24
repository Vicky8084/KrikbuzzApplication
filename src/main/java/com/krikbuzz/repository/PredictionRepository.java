package com.krikbuzz.repository;

import com.krikbuzz.dto.response.LeaderboardRow;
import com.krikbuzz.entity.Prediction;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {

    boolean existsByUserIdAndMatchIdAndGameNoAndInningsAndOverNo(
            Long userId, String matchId, int gameNo, int innings, int overNo);

    List<Prediction> findByMatchIdAndGameNoAndInningsAndOverNoAndPointsIsNull(
            String matchId, int gameNo, int innings, int overNo);

    @Query("""
            select new com.krikbuzz.dto.response.LeaderboardRow(
                p.userId, p.userName, coalesce(sum(p.points), 0L), count(p))
            from Prediction p
            where p.matchId = :matchId
            group by p.userId, p.userName
            order by coalesce(sum(p.points), 0L) desc, p.userName
            """)
    List<LeaderboardRow> leaderboard(@Param("matchId") String matchId);
}
