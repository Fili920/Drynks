package com.example.drynks.model;

import java.time.Instant;

public class CommentResponse {
    public Long id;
    public Long drinkId;
    public Long userId;
    public String username;
    public String text;
    public Instant createdAt;
}
