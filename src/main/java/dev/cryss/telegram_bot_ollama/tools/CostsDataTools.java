package dev.cryss.telegram_bot_ollama.tools;

import dev.cryss.telegram_bot_ollama.model.CostDraft;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Log4j2
public class CostsDataTools {

private final MongoTemplate mongoTemplate;

@Tool(description = """
        Retorna todos os registros de custos armazenados no banco de dados.
        A saída é uma lista onde cada item aparece em uma nova linha,
        no formato texto simples, para fácil interpretação pela IA.
        """)
public String getAllCosts(){

    var costsDraft = mongoTemplate.findAll (CostDraft.class);

    return  costsDraft.stream ()
            .map (Object::toString)
            .collect(Collectors.joining());
}

}
