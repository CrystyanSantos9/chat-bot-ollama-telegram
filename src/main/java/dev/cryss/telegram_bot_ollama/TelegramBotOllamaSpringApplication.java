package dev.cryss.telegram_bot_ollama;

import dev.cryss.telegram_bot_ollama.service.ChatOllamaTelegramBot;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@SpringBootApplication
@AutoConfigurationPackage
@Log4j2
public class TelegramBotOllamaSpringApplication {

	public static void main(String[] args) {
		ConfigurableApplicationContext context =
				new SpringApplicationBuilder (TelegramBotOllamaSpringApplication.class)
                .run(args);

		try{
			TelegramBotsApi telegramBotsApi = new TelegramBotsApi (DefaultBotSession.class);
			ChatOllamaTelegramBot chatOllamaTelegramBot = context.getBean (ChatOllamaTelegramBot.class);
			telegramBotsApi.registerBot (chatOllamaTelegramBot);
			log.info ("TelegramsBotAPI initialized successfully");

		}catch (TelegramApiException e){
			log.info ("TelegramsBotAPI initialization failed:{}", e.getMessage ());
		}
	}

}
