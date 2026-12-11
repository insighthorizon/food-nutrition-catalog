package io.github.insighthorizon.foodnutritioncatalog.data.repositories;

import io.github.insighthorizon.foodnutritioncatalog.data.entities.FoodEntity;
import io.github.insighthorizon.foodnutritioncatalog.data.entities.NutritionBasis;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@Import(PostgresTestConfiguration.class)
class FoodRepositoryTest {

    // Use real repository supplied by spring
    @Autowired
    private FoodRepository foodRepository;

    @Autowired
    private TestEntityManager entityManager;

    /*
    This tests that the explicitly chosen basis survives the database round trip.
   */
    @Test
    void savesAndReloadsFoodWithNutritionBasis() {
        /* 1. Arrange */
        // Save a FoodEntity with PER_100_MILLILITERS.
        FoodEntity food = new FoodEntity();
        food.setName("Example drink");
        food.setNutritionBasis(NutritionBasis.PER_100_MILLILITERS);
        food.setKcal((short) 40);
        food.setProtein(new BigDecimal("2.0"));
        food.setCarbs(new BigDecimal("5.0"));
        food.setFats(new BigDecimal("1.0"));

        /* 2. Act */
        long id = foodRepository.save(food).getFoodId();
        // Flush and clear the persistence context.
        entityManager.flush(); // flush() sends pending changes to PostgreSQL.
        entityManager.clear(); // clear() removes the managed entity from Hibernate’s persistence context, so findById has to load the row from the database instead of handing back the Java object you just saved.
        FoodEntity reloaded = foodRepository.findById(id).orElseThrow(); // Fetch it by its generated ID

        /* 3. Assert */
        // check the basis.
        assertEquals(NutritionBasis.PER_100_MILLILITERS, reloaded.getNutritionBasis());

        // @DataJpaTest rolls back the transaction afterward, so the test cleans up its own row.

    }


    private void saveFoodNamed(String name) {
        FoodEntity food = new FoodEntity();
        food.setCarbs(BigDecimal.ZERO);
        food.setProtein(BigDecimal.ZERO);
        food.setFats(BigDecimal.ZERO);
        food.setKcal((short)0);
        food.setName(name);

        foodRepository.save(food);
    }

    @Test
    void findsFoodsByNameIgnoringCaseWithSortingAndPagination() {
        // Insert Red Apple, Green Apple, and Banana in that order.
        saveFoodNamed("Red Apple");
        saveFoodNamed("Green Apple");
        saveFoodNamed("Banana");

        // Search for aPpLe, sorted by name ascending, with a page size of one.
        // Expect Green Apple on page 0, Red Apple on page 1, and two total matches.
        Page<FoodEntity> page0 = foodRepository.findByNameContainingIgnoreCase("aPpLe", PageRequest.of(0, 1, Sort.Direction.ASC, "name"));
        assertEquals(2, page0.getTotalElements()); // Total rows matching the search before pagination.
        assertEquals(1, page0.getNumberOfElements()); // number of elements in the page
        assertEquals("Green Apple", page0.getContent().getFirst().getName());
        Page<FoodEntity> page1 = foodRepository.findByNameContainingIgnoreCase("aPpLe", PageRequest.of(1, 1, Sort.Direction.ASC, "name"));
        assertEquals("Red Apple", page1.getContent().getFirst().getName());
        Page<FoodEntity> page2 = foodRepository.findByNameContainingIgnoreCase("aPpLe", PageRequest.of(2, 1, Sort.Direction.ASC, "name"));
        assertTrue(page2.isEmpty());

    }

}
