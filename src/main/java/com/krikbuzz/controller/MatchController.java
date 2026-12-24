package com.krikbuzz.controller;

import com.krikbuzz.dto.response.BallResponse;
import com.krikbuzz.dto.response.ScoreboardResponse;
import com.krikbuzz.service.MatchService;
import com.krikbuzz.service.SimulatorService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final SimulatorService simulatorService;

    public MatchController(MatchService matchService, SimulatorService simulatorService) {
        this.matchService = matchService;
        this.simulatorService = simulatorService;
    }

    @GetMapping
    public List<ScoreboardResponse> list() {
        return List.of(matchService.scoreboard(SimulatorService.MATCH_ID));
    }

    @GetMapping("/{id}")
    public ScoreboardResponse one(@PathVariable("id") String id) {
        return matchService.scoreboard(id);
    }

    @GetMapping("/{id}/balls")
    public Map<String, List<BallResponse>> balls(@PathVariable("id") String id,
                                                 @RequestParam(name = "since", defaultValue = "0") long since) {
        return Map.of("balls", matchService.ballsSince(id, since));
    }

    // sirf ADMIN (rule SecurityConfig me hai)
    @PostMapping("/{id}/simulate")
    public BallResponse simulate(@PathVariable("id") String id) {
        matchService.checkMatch(id);
        return simulatorService.nextBall();
    }
}
