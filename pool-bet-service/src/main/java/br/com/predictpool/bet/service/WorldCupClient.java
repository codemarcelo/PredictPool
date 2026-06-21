package br.com.predictpool.bet.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class WorldCupClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public WorldCupClient(
            RestTemplate restTemplate,
            @Value("${services.worldcup.base-url:http://localhost:8082}") String baseUrl
    ) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public WorldCupMatch match(String id) {
        try {
            return restTemplate.getForObject(baseUrl + "/api/world-cups/2026/matches/{id}", WorldCupMatch.class, id);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Não foi possível consultar a partida no serviço da Copa");
        }
    }

    public WorldCupMatch betEligibility(String id) {
        try {
            return restTemplate.getForObject(baseUrl + "/api/world-cups/2026/matches/{id}/bet-eligibility", WorldCupMatch.class, id);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Não foi possível validar a partida no serviço da Copa");
        }
    }
}

record WorldCupMatch(
        String id,
        String homeTeam,
        String awayTeam,
        String status,
        Integer homeScore,
        Integer awayScore,
        boolean acceptsBets
) {
}
