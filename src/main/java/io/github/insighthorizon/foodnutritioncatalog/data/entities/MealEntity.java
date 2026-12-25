package io.github.insighthorizon.foodnutritioncatalog.data.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A user's meal, dated by when the user consumed it.
 * A meal can be temporarily empty while its items are being assembled or replaced.
 * A completed meal must contain at least one item. (Service layer must enforce that.)
 */
@Entity
public class MealEntity {

    /** Used by JPA when loading a meal. */
    protected MealEntity() {}

    /**
     * Creates a meal for the given user. Add foods with {@link #addItem} before saving.
     *
     * @param consumedAt the instant the user consumed the meal
     * @param user the owner of the meal
     */
    public MealEntity(Instant consumedAt,
                      UserEntity user) {
        this.consumedAt = consumedAt;
        this.user = user;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long mealId;

    @Column(nullable = false)
    private Instant consumedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    // MealItemEntity.meal owns the foreign key. JPA cascades operations from
    // the meal to its items and deletes removed items when it flushes changes.
    @OneToMany(
            mappedBy = "meal",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<MealItemEntity> items = new ArrayList<>();


    public long getMealId() {
        return mealId;
    }

    public Instant getConsumedAt() {
        return consumedAt;
    }

    public void setConsumedAt(Instant consumedAt) {
        this.consumedAt = consumedAt;
    }

    public UserEntity getUser() {
        return user;
    }

    /**
     * Use {@link #addItem} and {@link #removeItem} to keep both sides of the
     * relationship in sync. Individual quantities can still be corrected.
     *
     * @return an unmodifiable view of the items
     */
    public List<MealItemEntity> getItems() {
        return Collections.unmodifiableList(items);
    }

    /**
     * Adds a serving of a catalog food to this meal.
     *
     * @param food the food consumed
     * @param quantity the amount in grams or milliliters, according to the food's nutrition basis
     */
    public void addItem(FoodEntity food, BigDecimal quantity) {
        items.add(new MealItemEntity(this, food, quantity));
    }

    /**
     * Removes the item if it belongs to this meal. The food stays in the catalog.
     *
     * @param item the serving to remove
     */
    public void removeItem(MealItemEntity item) {
        if (items.remove(item)) {
            item.detachFromMeal();
        }
    }
}
