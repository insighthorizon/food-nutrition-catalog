package io.github.insighthorizon.foodnutritioncatalog.data.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * One food and the quantity consumed in a meal. Each food can appear once per meal.
 * Nutrient calculations use the current catalog values, so corrections also
 * apply to previously logged meals.
 */
@Entity
public class MealItemEntity {

    /** Used by JPA when loading a meal item. */
    protected MealItemEntity() {}

    /** Called by {@link MealEntity#addItem} to link the new item to its meal. */
    MealItemEntity(MealEntity meal,
                          FoodEntity food,
                          BigDecimal quantity) {
        this.meal = meal;
        this.food = food;
        this.quantity = quantity;
        this.nutritionBasis = food.getNutritionBasis();
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long mealItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "meal_id", nullable = false)
    private MealEntity meal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "food_id", nullable = false)
    private FoodEntity food;

    @Column(precision = 5, scale = 1, nullable = false)
    private BigDecimal quantity;

    // PostgreSQL checks (food_id, nutrition_basis) together. Copying the basis
    // prevents a catalog edit from changing the unit of a logged quantity.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private NutritionBasis nutritionBasis;

    public long getMealItemId() {
        return mealItemId;
    }

    public MealEntity getMeal() {
        return meal;
    }

    public FoodEntity getFood() {
        return food;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    /** @param quantity the corrected amount in the original unit (grams or milliliters) */
    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public NutritionBasis getNutritionBasis() {
        return nutritionBasis;
    }

    /** Clears the back-reference after {@link MealEntity#removeItem} removes this item. */
    void detachFromMeal() {
        this.meal = null;
    }

}
