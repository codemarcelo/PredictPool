package br.com.predictpool.worldcup.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "worldcup.external")
public record WorldCupExternalProperties(
        boolean enabled,
        String baseUrl,
        String competitionCode,
        int season,
        String apiToken
) {
}
