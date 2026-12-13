package com.Drynksinc.interactions_service.controller;

import com.Drynksinc.interactions_service.dto.RatingRequest;
import com.Drynksinc.interactions_service.security.AuthUser;
import com.Drynksinc.interactions_service.security.JwtService;
import com.Drynksinc.interactions_service.service.RatingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/drinks/{drinkId}/rating")
public class RatingController {

    private final RatingService ratingService;
    private final JwtService jwtService;

    public RatingController(RatingService ratingService, JwtService jwtService) {
        this.ratingService = ratingService;
        this.jwtService = jwtService;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(
            @PathVariable Long drinkId,
            @Valid @RequestBody RatingRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        AuthUser user = jwtService.parse(authHeader)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticação necessária"));

        ratingService.rate(drinkId, request, user);
    }
}