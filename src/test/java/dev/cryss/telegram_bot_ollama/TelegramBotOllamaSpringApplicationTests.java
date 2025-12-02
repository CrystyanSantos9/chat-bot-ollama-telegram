package dev.cryss.telegram_bot_ollama;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"telegram.bot.api.token=TOKEN"
})
class TelegramBotOllamaSpringApplicationTests {

	@Test
	void contextLoads() {
	}

}
