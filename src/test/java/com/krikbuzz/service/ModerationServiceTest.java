package com.krikbuzz.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ModerationServiceTest {

    @Test
    void wordListBlocksWithoutAi() {
        ModerationService service = new ModerationService((system, user) -> Optional.empty());
        assertTrue(service.isAbusive("you IDIOT"));
    }

    @Test
    void aiVerdictIsUsed() {
        ModerationService service = new ModerationService((system, user) -> Optional.of("BLOCK"));
        assertTrue(service.isAbusive("some disguised abuse"));
    }

    @Test
    void chatStaysOpenWhenAiIsDown() {
        ModerationService service = new ModerationService((system, user) -> Optional.empty());
        assertFalse(service.isAbusive("What a shot"));
    }
}
