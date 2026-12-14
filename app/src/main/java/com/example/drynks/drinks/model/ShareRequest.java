package com.example.drynks.drinks.model;

public class ShareRequest {
    public final long toUserId, drinkId;
    public final String message;

    public ShareRequest(long toUserId, long drinkId, String message) {
        this.toUserId = toUserId;
        this.drinkId = drinkId;
        this.message = message;
    }
}