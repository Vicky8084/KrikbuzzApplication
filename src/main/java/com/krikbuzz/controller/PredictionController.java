package com.krikbuzz.controller;

import com.krikbuzz.dto.request.PredictionRequest;
import com.krikbuzz.dto.response.LeaderboardRow;
import com.krikbuzz.dto.response.OpenOver;
import com.krikbuzz.dto.response.PredictionResponse;
import com.krikbuzz.service.PredictionService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @GetMapping("/predictions/open")
    public OpenOver open(@PathVariable("id") String id) {
        return predictionService.openOver(id);
    }

    // user kaun hai ye token se aata hai, request body se nahi
    @PostMapping("/predictions")
    public PredictionResponse predict(@PathVariable("id") String id,
                                      @AuthenticationPrincipal Jwt jwt,
                                      @Valid @RequestBody PredictionRequest request) {
        return predictionService.predict(id, Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("name"), request);
    }

    @GetMapping("/leaderboard")
    public Map<String, List<LeaderboardRow>> leaderboard(@PathVariable("id") String id) {
        return Map.of("leaderboard", predictionService.leaderboard(id));
    }
}
