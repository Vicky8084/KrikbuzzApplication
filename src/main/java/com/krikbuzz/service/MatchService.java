package com.krikbuzz.service;

import com.krikbuzz.dto.response.BallResponse;
import com.krikbuzz.repository.BallRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MatchService {

    private final BallRepository ballRepository;

    public MatchService(BallRepository ballRepository) {
        this.ballRepository = ballRepository;
    }

    public List<BallResponse> ballsSince(String matchId, long since) {
        checkMatch(matchId);
        return ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since)
                .stream().map(BallResponse::from).toList();
    }

    public void checkMatch(String matchId) {
        if (!SimulatorService.MATCH_ID.equals(matchId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found");
        }
    }
}
