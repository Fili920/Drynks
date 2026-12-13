package com.Drynksinc.interactions_service.service;

import com.Drynksinc.interactions_service.dto.DrinkStatsResponse;
import com.Drynksinc.interactions_service.repository.CommentRepository;
import com.Drynksinc.interactions_service.repository.RatingRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private final CommentRepository commentRepository;
    private final RatingRepository ratingRepository;

    public StatsService(CommentRepository commentRepository, RatingRepository ratingRepository) {
        this.commentRepository = commentRepository;
        this.ratingRepository = ratingRepository;
    }

    public List<DrinkStatsResponse> getStats(List<Long> drinkIds) {
        return drinkIds.stream()
                .map(this::getStatsForDrink)
                .toList();
    }

    private DrinkStatsResponse getStatsForDrink(Long drinkId) {
        long commentCount = commentRepository.countByDrinkId(drinkId);

        List<Object[]> histogramRaw = ratingRepository.getRatingHistogram(drinkId);

        Map<Integer, Long> histogram = new HashMap<>();
        for (int i = 1; i <= 5; i++) {
            histogram.put(i, 0L);
        }

        for (Object[] row : histogramRaw) {
            Integer stars = (Integer) row[0];
            Long count = (Long) row[1];
            histogram.put(stars, count);
        }

        return new DrinkStatsResponse(drinkId, commentCount, histogram);
    }
}