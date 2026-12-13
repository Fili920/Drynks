package com.example.drynks.model;

import java.time.Instant;

public class ShareResponse {
    public Long id;
    public Long fromUserId;
    public Long toUserId;
    public Long drinkId;
    public String message;
    public boolean read;
    public Instant createdAt;
}
