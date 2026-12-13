package com.example.drynks.drinks.model;

public class DrinkDetail extends DrinkSummary {
    public String description, ingredients, steps;
    public Double latitude, longitude;   // Double, because they can be null
}