package dev.cryss.telegram_bot_ollama.repository;

import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.convert.DefaultDbRefResolver;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

@Configuration
@EnableAutoConfiguration
public class TestMongoConfig {

    @Bean
    public MongoTemplate customMongoTemplate(MongoDatabaseFactory mongoDatabaseFactory, MongoMappingContext mongoMappingContext){
        MappingMongoConverter converter = new MappingMongoConverter (new DefaultDbRefResolver (mongoDatabaseFactory), mongoMappingContext);
        converter.afterPropertiesSet ();
        return new MongoTemplate (mongoDatabaseFactory, converter);
    }

}
