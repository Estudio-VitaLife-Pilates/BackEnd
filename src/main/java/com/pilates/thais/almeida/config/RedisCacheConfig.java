
package com.pilates.thais.almeida.config;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class RedisCacheConfig {

    @Bean
    public RedisCacheManager redisCacheManager(
            org.springframework.data.redis.connection.RedisConnectionFactory connectionFactory) {

        RedisCacheConfiguration configuracaoPadrao =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofMinutes(5))
                        .serializeValuesWith(
                                RedisSerializationContext.SerializationPair
                                        .fromSerializer(
                                                // sem o JavaTimeModule, LocalDate (alunos recentes) nao grava no cache
                                                new GenericJackson2JsonRedisSerializer()
                                                        .configure(mapper -> mapper.registerModule(new JavaTimeModule()))
                                        )
                        );

        Map<String, RedisCacheConfiguration> caches = new HashMap<>();

        caches.put("dashboardKpis",
                configuracaoPadrao.entryTtl(Duration.ofMinutes(1)));

        caches.put("dashboardAlertas",
                configuracaoPadrao.entryTtl(Duration.ofMinutes(1)));

        caches.put("dashboardDesempenho",
                configuracaoPadrao.entryTtl(Duration.ofMinutes(5)));

        caches.put("dashboardAlunosRecentes",
                configuracaoPadrao.entryTtl(Duration.ofMinutes(2)));

        caches.put("dashboardMetricasAlunos",
                configuracaoPadrao.entryTtl(Duration.ofMinutes(5)));

        caches.put("dashboardMetricasAulas",
                configuracaoPadrao.entryTtl(Duration.ofMinutes(5)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(configuracaoPadrao)
                .withInitialCacheConfigurations(caches)
                .build();
    }
}
