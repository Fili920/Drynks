package com.Drynksinc.interactions_service.service;

import com.Drynksinc.interactions_service.dto.RatingRequest;
import com.Drynksinc.interactions_service.model.Rating;
import com.Drynksinc.interactions_service.repository.RatingRepository;
import com.Drynksinc.interactions_service.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final DrinksClient drinksClient;

    public RatingService(RatingRepository ratingRepository, DrinksClient drinksClient) {
        this.ratingRepository = ratingRepository;
        this.drinksClient = drinksClient;
    }

    @Transactional
    public void rate(Long drinkId, RatingRequest request, AuthUser user) {
        Optional<Rating> existing = ratingRepository.findByDrinkIdAndUserId(drinkId, user.id());

        Rating rating;
        if (existing.isPresent()) {
            rating = existing.get();
            rating.setStars(request.stars());
        } else {
            rating = new Rating();
            rating.setDrinkId(drinkId);
            rating.setUserId(user.id());
            rating.setStars(request.stars());
        }

        ratingRepository.save(rating);

        // Recalcula a média e atualiza o serviço de Bebidas
        updateAverageOnDrinksService(drinkId);
    }

    private void updateAverageOnDrinksService(Long drinkId) {
        List<Rating> ratings = ratingRepository.findByDrinkId(drinkId);

        if (ratings.isEmpty()) {
            drinksClient.updateRating(drinkId, 0.0, 0);
            return;
        }

        double sum = ratings.stream().mapToInt(Rating::getStars).sum();
        double avg = sum / ratings.size();
        int count = ratings.size();

        drinksClient.updateRating(drinkId, avg, count);
    }
}