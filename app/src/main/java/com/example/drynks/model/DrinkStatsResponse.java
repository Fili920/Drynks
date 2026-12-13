package com.example.drynks.model;

import java.util.Map;

public class DrinkStatsResponse {
    public Long drinkId;
    public long commentCount;
    public Map<Integer, Long> ratingHistogram;
}
