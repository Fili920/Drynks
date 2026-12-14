package com.example.drynks.users.model;

import com.example.drynks.drinks.model.UserSummary;

import java.util.List;

public class UserPage {
    public List<UserSummary> content;
    public boolean last;
    public long totalElements;
    public int totalPages;
    public int number;
}
