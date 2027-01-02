package com.yearis.e_commerce.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.databind.JavaType;
import com.meilisearch.sdk.Client;
import com.meilisearch.sdk.Config;
import com.meilisearch.sdk.Index;
import com.meilisearch.sdk.exceptions.MeilisearchException;
import com.meilisearch.sdk.json.JsonHandler;
import com.meilisearch.sdk.model.Settings;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Configuration
public class MeiliSearchConfig {
    
    @Value("${meilisearch.host}")
    private String host;

    @Value("${meilisearch.api-key}")
    private String apiKey;

    @Bean
    public Client meilisearchClient(JsonMapper jsonMapper) {

        JsonHandler jackson3Handler = new JsonHandler() {

            @Override
            public String encode(Object o) throws MeilisearchException {
                
                return jsonMapper.writeValueAsString(o);
            }

            @Override
            public <T> T decode(Object o, Class<T> targetClass, Class<?>... parameters) throws MeilisearchException {
                
                String json = (o instanceof String s) ? s : jsonMapper.writeValueAsString(o);

                if (parameters != null && parameters.length > 0) {
                    JavaType type = jsonMapper.getTypeFactory().constructParametricType(targetClass, parameters);

                    return jsonMapper.readValue(json, type);
                }

                return jsonMapper.readValue(json, targetClass);
            }
        };

        return new Client(new Config(host, apiKey, jackson3Handler));
    }

    @Bean
    public ApplicationRunner configureMeilisearchIndex(Client client) {
        return args -> {
            try {
                try {
                    client.getIndex("skus");
                } catch (Exception e) {
                    client.createIndex("skus", "skuId");
                }

                Index index = client.index("skus");

                Settings settings = new Settings();

                settings.setSearchableAttributes(new String[]{
                        "name", "brand", "categories", "skuCode", "variantAttributes"
                });

                settings.setFilterableAttributes(new String[]{
                        "brand", "categories", "catalogId", "sellerId", "inStock", "discountedPrice", "averageRating"
                });

                settings.setSortableAttributes(new String[]{
                        "discountedPrice", "averageRating", "salesCount", "updatedAt"
                });

                index.updateSettings(settings);

                log.info("Configured Meilisearch 'skus' index");
            } catch (Exception e) {

                log.warn("Could not configure Meilisearch index on startup: {}", e.getMessage());
            }
        };
    }
}
