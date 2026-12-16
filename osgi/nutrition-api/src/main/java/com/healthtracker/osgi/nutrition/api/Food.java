package com.healthtracker.osgi.nutrition.api;

// One item in the food catalogue (UC4.1). Same fields as the Spring Boot Food entity,
// but a plain Java class: OSGi does not use JPA here.
public class Food implements FoodInfo {
    private Long id;
    private String name;
    private double servingSize;
    private String servingUnit;
    private double calories;   // kcal per serving
    private double protein;    // grams per serving
    private double carbs;
    private double fat;
    private String allergens = "";   // "PEANUT,DAIRY"
    private boolean halal;
    private boolean vegetarian;
    private MealType category;

    public Food() {
    }

    public Food(String name, double servingSize, String servingUnit, double calories, double protein,
                double carbs, double fat, String allergens, boolean halal, boolean vegetarian, MealType category) {
        this.name = name;
        this.servingSize = servingSize;
        this.servingUnit = servingUnit;
        this.calories = calories;
        this.protein = protein;
        this.carbs = carbs;
        this.fat = fat;
        this.allergens = allergens;
        this.halal = halal;
        this.vegetarian = vegetarian;
        this.category = category;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getServingSize() { return servingSize; }
    public void setServingSize(double servingSize) { this.servingSize = servingSize; }
    public String getServingUnit() { return servingUnit; }
    public void setServingUnit(String servingUnit) { this.servingUnit = servingUnit; }
    public double getCalories() { return calories; }
    public void setCalories(double calories) { this.calories = calories; }
    public double getProtein() { return protein; }
    public void setProtein(double protein) { this.protein = protein; }
    public double getCarbs() { return carbs; }
    public void setCarbs(double carbs) { this.carbs = carbs; }
    public double getFat() { return fat; }
    public void setFat(double fat) { this.fat = fat; }
    public String getAllergens() { return allergens; }
    public void setAllergens(String allergens) { this.allergens = allergens; }
    public boolean isHalal() { return halal; }
    public void setHalal(boolean halal) { this.halal = halal; }
    public boolean isVegetarian() { return vegetarian; }
    public void setVegetarian(boolean vegetarian) { this.vegetarian = vegetarian; }
    public MealType getCategory() { return category; }
    public void setCategory(MealType category) { this.category = category; }
}
