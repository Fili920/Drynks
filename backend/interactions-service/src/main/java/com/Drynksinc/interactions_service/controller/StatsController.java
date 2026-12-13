package com.Drynksinc.interactions_service.controller;

import com.Drynksinc.interactions_service.dto.DrinkStatsResponse;
import com.Drynksinc.interactions_service.service.StatsService;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping
    public List<DrinkStatsResponse> getStats(@RequestParam String drinkIds) {
        List<Long> ids = Arrays.stream(drinkIds.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());

        return statsService.getStats(ids);
    }
}