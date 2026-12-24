package com.krikbuzz.client;

import java.util.Optional;

// AI se baat karne ka interface. Khali Optional matlab AI abhi available nahi.
public interface LlmClient {

    Optional<String> complete(String systemPrompt, String userText);
}
