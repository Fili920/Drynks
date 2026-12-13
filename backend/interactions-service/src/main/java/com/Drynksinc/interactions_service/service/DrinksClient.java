package com.Drynksinc.interactions_service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
public class DrinksClient {

    private static final Logger log = LoggerFactory.getLogger(DrinksClient.class);

    private final RestTemplate restTemplate = new RestTemplate();
    private final String drinksServiceUrl;
    private final String internalSecret;

    public DrinksClient(
            @Value("${app.drinks-service.url}") String drinksServiceUrl,
            @Value("${app.internal.secret}") String internalSecret) {
        this.drinksServiceUrl = drinksServiceUrl;
        this.internalSecret = internalSecret;
    }

    /**
     * Atualiza a média e o número de avaliações no serviço de Bebidas.
     * Se falhar, apenas regista o erro 
     */
    public void updateRating(Long drinkId, double avgRating, int ratingCount) {
        String url = drinksServiceUrl + "/internal/drinks/" + drinkId + "/rating";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Internal-Key", internalSecret);

        Map<String, Object> body = Map.of(
                "avgRating", avgRating,
                "ratingCount", ratingCount
        );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            restTemplate.exchange(url, HttpMethod.PUT, entity, String.class);
        } catch (RestClientException e) {
            log.warn("Não foi possível atualizar a média da bebida {} no drinks-service: {}", drinkId, e.getMessage());
        }
    }
}