package com.Drynksinc.drinks_service.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;

public record RatingUpdate(@DecimalMin("0.0") @DecimalMax("5.0") double avgRating, @Min(0) int ratingCount) {}atingCount) {}