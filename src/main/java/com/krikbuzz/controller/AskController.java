package com.krikbuzz.controller;

import com.krikbuzz.dto.request.AskRequest;
import com.krikbuzz.dto.response.AskResponse;
import com.krikbuzz.service.AskService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}/ask")
public class AskController {

    private final AskService askService;

    public AskController(AskService askService) {
        this.askService = askService;
    }

    @PostMapping
    public AskResponse ask(@PathVariable("id") String id, @Valid @RequestBody AskRequest request) {
        return new AskResponse(askService.ask(id, request.question()));
    }
}
