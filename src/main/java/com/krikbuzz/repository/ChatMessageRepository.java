package com.krikbuzz.repository;

import com.krikbuzz.entity.ChatMessage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findTop50ByMatchIdOrderByIdDesc(String matchId);
}
