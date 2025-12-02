package dev.cryss.telegram_bot_ollama.seeds;

import dev.cryss.telegram_bot_ollama.model.Category;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Log4j2
public class CategoryInitializer implements CommandLineRunner {

    private final MongoTemplate mongoTemplate;

    @Override
    public void run(String... args) throws Exception {
        List<String> defaultCategories = List.of(
                "Casa",
                "Saúde",
                "Transporte",
                "Comida",
                "Lazer"
        );

        for(String name: defaultCategories){
            //verifica se já existe
            boolean exists = mongoTemplate.exists (Query.query (Criteria.where ("name").is (name)), Category.class);

            if(!exists){
                Category category = new Category();
                category.setName(name);
                mongoTemplate.save(category);
                log.info ("method={}" + "categorySaved={}","categoryInitializer", name);
            }
        }

    }
}
