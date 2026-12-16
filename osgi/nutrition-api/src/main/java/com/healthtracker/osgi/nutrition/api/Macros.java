package com.healthtracker.osgi.nutrition.api;

// Calories (kcal) and macros (grams). Values are rounded to 1 decimal place.
public record Macros(double calories, double protein, double carbs, double fat) {

    public static final Macros ZERO = new Macros(0, 0, 0, 0);

    public Macros plus(Macros other) {
        return new Macros(calories + other.calories, protein + other.protein,
                carbs + other.carbs, fat + other.fat);
    }

    public Macros times(double factor) {
        return new Macros(round(calories * factor), round(protein * factor),
                round(carbs * factor), round(fat * factor));
    }

    public static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
