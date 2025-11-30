package dev.cryss.telegram_bot_ollama.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnableAutoConfiguration
class ChatServiceTest {

    @Autowired
    private ChatService chatService;

    @Test
    void ask() {
        var response = chatService.ask ("oi");

        assert response != null;
    }
}