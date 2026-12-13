package com.example.drynks.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class FavoriteListResponse {
    public Long id;
    public String name;
    public Instant createdAt;
    public List<Long> drinkIds = new ArrayList<>();
}
