package dev.cryss.telegram_bot_ollama.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.cryss.telegram_bot_ollama.tools.CostsDataTools;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.json.JSONObject;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.stereotype.Component;

@Component
@Log4j2
@RequiredArgsConstructor
public class ChatService {

    private final OllamaChatModel chatModel;

    private final CostsDataTools costsDataTools;

    public String ask(String prompt){

        MessageWindowChatMemory windowChatMemory = MessageWindowChatMemory
                .builder ()
                .maxMessages (10)
                .build ();

        MessageChatMemoryAdvisor chatMemoryAdvisor = MessageChatMemoryAdvisor
                .builder (windowChatMemory)
                .build ();

        try{

            String response = ChatClient.create (chatModel)
                    .prompt (prompt)
                    .advisors (new SimpleLoggerAdvisor (), chatMemoryAdvisor)
                    .tools (costsDataTools)
                    .call ()
                    .content ();

            assert response !=null;

            return response;

            // aqui é para selecionar apenas alguns campos //
//            JSONObject jsonObject = new JSONObject ();

            // aqui é para selecionar apenas alguns campos
//            return jsonObject.getJSONArray ("choices")
//                    .getJSONObject (0)
//                    .getJSONObject ("message")
//                    .getString ("content").trim ();

        }catch (Exception e){
            log.info ("Error ao se comunicar com o modelo" + "error={}", e.getMessage ());
            throw new RuntimeException ("Error ao se comunicar com o modelo");
        }

    }

}
