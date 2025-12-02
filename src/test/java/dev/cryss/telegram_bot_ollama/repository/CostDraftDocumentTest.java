package dev.cryss.telegram_bot_ollama.repository;


import dev.cryss.telegram_bot_ollama.model.CostDraft;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@DataMongoTest
@ExtendWith (SpringExtension.class)
@ContextConfiguration(classes = {TestMongoConfig.class})
@RequiredArgsConstructor(onConstructor_ = @__(@Autowired))
public class CostDraftDocumentTest {

//    @Autowired
    private final MongoTemplate mongoTemplate;
//    private final MongoTemplate mongoTemplate;

    @Test
    public void listaCategorais(){
        mongoTemplate.findAll (CostDraft.class, "costs");
    }
}
