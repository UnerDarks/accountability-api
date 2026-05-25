package com.domanitech.accountability.config.cache;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.util.concurrent.TimeUnit;

/**
 * Caffeine in-memory cache configuration.
 *
 * <p>Caches registradas:</p>
 * <ul>
 *   <li><b>reconciliation</b> — resultado da conciliação NF ↔ Comprovante por prestação.
 *       TTL de 2 minutos. O algoritmo de matching é O(n²) sobre os documentos, portanto
 *       cacheamos para evitar reprocessamento em cada troca de tab pelo analista.</li>
 *   <li><b>riskScore</b>   — score de risco calculado por prestação.
 *       TTL de 2 minutos. Internamente chama reconcile(), que também é cacheado.</li>
 * </ul>
 *
 * <p>O TTL de 2 min é intencional: curto o suficiente para refletir novos documentos
 * enviados pelo financeiro, longo o suficiente para absorver múltiplas trocas de tab
 * em uma sessão de revisão típica.</p>
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /** Tempo de expiração compartilhado entre caches pesados. */
    private static final long HEAVY_TTL_MINUTES = 2;

    /** Máximo de entradas por cache (uma por prestação — suporta até N revisões simultâneas). */
    private static final long MAX_ENTRIES = 500;

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();

        // Cada cache tem sua própria instância Caffeine para permitir TTLs distintos no futuro.
        manager.registerCustomCache("reconciliation", buildCache(HEAVY_TTL_MINUTES));
        manager.registerCustomCache("riskScore",      buildCache(HEAVY_TTL_MINUTES));

        return manager;
    }

    private Cache<Object, Object> buildCache(long ttlMinutes) {
        return Caffeine.newBuilder()
                .expireAfterWrite(ttlMinutes, TimeUnit.MINUTES)
                .maximumSize(MAX_ENTRIES)
                .recordStats()          // expõe métricas via Actuator (optional)
                .build();
    }
}
