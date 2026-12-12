package com.example.drynks.drinks.viewmodel;

public final class Categories {
    public static String label(String c) {
        if (c == null) return "Outra";
        switch (c) {
            case "COCKTAIL":   return "Cocktail";
            case "COFFEE":     return "Café";
            case "TEA":        return "Chá";
            case "SMOOTHIE":   return "Batido";
            case "SOFT_DRINK": return "Refrigerante";
            default:           return "Outra";
        }
    }
}