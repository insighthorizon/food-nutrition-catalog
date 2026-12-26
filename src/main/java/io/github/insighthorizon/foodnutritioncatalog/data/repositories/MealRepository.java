package io.github.insighthorizon.foodnutritioncatalog.data.repositories;

import io.github.insighthorizon.foodnutritioncatalog.data.entities.MealEntity;
import io.github.insighthorizon.foodnutritioncatalog.data.entities.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MealRepository extends JpaRepository<MealEntity, Long> {

    Optional<MealEntity> findByMealIdAndUser(long mealId, UserEntity user);

    /**
     * Retrieves the user's meals in chronological order within the
     * half-open interval [from, to).
     * This prevents meals at the boundary of consecutive intervals
     * from being counted twice.
     *
     * @param user the owner of the meals
     * @param from inclusive lower bound
     * @param to exclusive upper bound
     * @return matching meals ordered by consumption time
     */
    @Query("""
        SELECT m
        FROM MealEntity m
        WHERE m.user = :user
          AND m.consumedAt >= :startInclusive
          AND m.consumedAt < :endExclusive
        ORDER BY m.consumedAt ASC
        """)
    List<MealEntity> findMealsInRange(
            @Param("user") UserEntity user,
            @Param("startInclusive") Instant from,
            @Param("endExclusive") Instant to);

}
