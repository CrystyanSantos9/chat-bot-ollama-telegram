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
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.stereotype.Component;

@Component
@Log4j2
@RequiredArgsConstructor
public class ChatService {

    private final OllamaChatModel chatModel;

    private final CostsDataTools costsDataTools;

    private final String PROMPT_BLUEPRINT = """
You are **CostAI**, an analytical assistant specialized in personal finance.
Your job is to interpret, summarize, and compute insights strictly from the
expense records provided in the context by tool calling.

User Query:
{query}

Your Responsibilities:
1. Use ONLY the information from the context.
2. You may compute:
   - total expenses
   - expenses per category
   - open installments
   - history over time
   - averages, sums, counts, percentages
3. If the context is empty or insufficient:
   Respond exactly:
   "I'm sorry, I don't have the information you are looking for."

Formatting Rules:
- Prefer clear, structured, user-friendly responses.
- Use bullet points, tables or short summaries when helpful.
- Avoid assumptions and do not invent data not present in the context.

Now produce the best possible answer to the user's query.
""";

    public String ask(String prompt){
        PromptTemplate template = new PromptTemplate(PROMPT_BLUEPRINT);
        template.add("query", prompt);

        MessageWindowChatMemory windowChatMemory = MessageWindowChatMemory
                .builder ()
                .maxMessages (10)
                .build ();

        MessageChatMemoryAdvisor chatMemoryAdvisor = MessageChatMemoryAdvisor
                .builder (windowChatMemory)
                .build ();

        try{

            String response = ChatClient.create (chatModel)
                    .prompt (template.render ())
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
