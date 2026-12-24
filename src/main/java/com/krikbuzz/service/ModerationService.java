package com.krikbuzz.service;

import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

// abhi sirf word list. Part 10 me isme AI moderation judega.
@Service
public class ModerationService {

    private static final Pattern BLOCKED = Pattern.compile(
            "\\b(idiot|stupid|moron|bastard|chutiya|kamina|harami)\\b", Pattern.CASE_INSENSITIVE);

    public boolean isAbusive(String text) {
        return BLOCKED.matcher(text).find();
    }
}
