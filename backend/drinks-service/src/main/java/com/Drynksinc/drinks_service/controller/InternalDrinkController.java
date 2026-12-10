
package com.Drynksinc.drinks_service.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import com.Drynksinc.drinks_service.model.Drink;
import com.Drynksinc.drinks_service.repository.DrinkRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;



@RestController
@RequestMapping("/internal/drinks")
public class InternalDrinkController {

    private final DrinkRepository repo;
    private final byte[] secret;

    public InternalDrinkController(DrinkRepository repo, @Value("${app.internal.secret}") String secret) {
        this.repo = repo;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }
    @PutMapping("/{id}/rating")
    public void updateRating(@PathVariable Long id,
                             @RequestHeader(value = "X-Internal-Key", required = false) String key,
                             @Valid @RequestBody RatingUpdate body) {
        // constant-time comparison so response timing can't be used to guess the key
        if (key == null || !MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), secret)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Segredo interno em falta ou errado.");
        }

        if (repo.updateRating(id, body.avgRating(), body.ratingCount()) == 0)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "A bebida não existe.");
        d.setAvgRating(body.avgRating());
        d.setRatingCount(body.ratingCount());
        repo.save(d);
    }
}