package io.github.insighthorizon.foodnutritioncatalog.models.dto;

import io.github.insighthorizon.foodnutritioncatalog.data.entities.NutritionBasis;
import io.github.insighthorizon.foodnutritioncatalog.models.validation.ValidFoodNutrition;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.junit.jupiter.api.Test;


import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
Validation tests.
Tests: FoodDTO and the real Jakarta validator, without starting Spring or PostgreSQL.
 */
class FoodDTOValidationTest {

    @Test
    void reportsKcalErrorWhenEnergyIsBelowMacroBasedMinimum() {
        /*
        Arrange: 10 g of each macro gives a minimum of 153 kcal.
        - minimum 3.5 kcal per 1 gram of protein/carb
        - minimum 8.3 kcal per 1 gram of fat
         */
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setProtein(BigDecimal.TEN);
        food.setCarbs(BigDecimal.TEN);
        food.setFats(BigDecimal.TEN);
        food.setKcal((short) 152);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            /* Act */
            Validator validator = factory.getValidator();
            // Apply the constraints for the Save group and returns a set of violations
            var violations = validator.validate(food, FoodDTO.Save.class);

            /* Assert */
            // Check that there is exactly one violation
            assertEquals(1, violations.size());
            var violation = violations.iterator().next();
            // Attempt to retrieve the violation and check that it's property is "kcal"
            assertEquals("kcal", violation.getPropertyPath().toString());
            // Check that the failing validation constraint was ValidFoodNutrition (our Class-level constraint)
            assertEquals(ValidFoodNutrition.class,
                    violation.getConstraintDescriptor().getAnnotation().annotationType());
        }
    }

    @Test
    void acceptsFoodAtMacroBasedEnergyMinimum() {
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setProtein(BigDecimal.TEN);
        food.setCarbs(BigDecimal.TEN);
        food.setFats(BigDecimal.TEN);
        food.setKcal((short) 153);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            /* Act */
            Validator validator = factory.getValidator();
            // Apply the constraints for the Save group and returns a set of violations
            var violations = validator.validate(food, FoodDTO.Save.class);

            /* Assert */
            // Check that there were no violations
            assertTrue(violations.isEmpty(), violations::toString); // If isEmpty() returns true, the test passes. If it returns false, JUnit calls toString() and includes the result in the failure message.
            // Or: assertEquals(0, violations.size());
        }
    }

    @Test void reportNutritionBasisErrorWhenSolidMassTooHigh() {
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setNutritionBasis(NutritionBasis.PER_100_GRAMS);
        food.setProtein(BigDecimal.valueOf(50));
        food.setCarbs(BigDecimal.valueOf(50.1));
        food.setFats(BigDecimal.ZERO);
        food.setKcal((short) 380);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            /* Act */
            Validator validator = factory.getValidator();
            // Apply the constraints for the Save group and returns a set of violations
            var violations = validator.validate(food, FoodDTO.Save.class);

            /* Assert */
            // Check that there is exactly one violation
            assertEquals(1, violations.size());
            var violation = violations.iterator().next();
            // Attempt to retrieve the violation and check that it's property is "nutritionBasis"
            assertEquals("nutritionBasis", violation.getPropertyPath().toString());
            // Check that the failing validation constraint was ValidFoodNutrition (our Class-level constraint)
            assertEquals(ValidFoodNutrition.class,
                    violation.getConstraintDescriptor().getAnnotation().annotationType());
        }
    }

    @Test
    void acceptsFoodAtSolidMassMaximum() {
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setNutritionBasis(NutritionBasis.PER_100_GRAMS);
        food.setProtein(BigDecimal.valueOf(50));
        food.setCarbs(BigDecimal.valueOf(50));
        food.setFats(BigDecimal.ZERO);
        food.setKcal((short) 380);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            /* Act */
            Validator validator = factory.getValidator();
            // Apply the constraints for the Save group and returns a set of violations
            var violations = validator.validate(food, FoodDTO.Save.class);

            /* Assert */
            // Check that there were no violations
            assertTrue(violations.isEmpty(), violations::toString); // If isEmpty() returns true, the test passes. If it returns false, JUnit calls toString() and includes the result in the failure message.
        }
    }

    @Test
    void reportNutritionBasisErrorWhenLiquidMassTooHigh() {
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setNutritionBasis(NutritionBasis.PER_100_MILLILITERS);
        food.setProtein(BigDecimal.valueOf(75));
        food.setCarbs(BigDecimal.valueOf(75.1));
        food.setFats(BigDecimal.ZERO);
        food.setKcal((short) (150.1 * 4));

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            /* Act */
            Validator validator = factory.getValidator();
            // Apply the constraints for the Save group and returns a set of violations
            var violations = validator.validate(food, FoodDTO.Save.class);

            /* Assert */
            // Check that there is exactly one violation
            assertEquals(1, violations.size());
            var violation = violations.iterator().next();
            // Attempt to retrieve the violation and check that it's property is "nutritionBasis"
            assertEquals("nutritionBasis", violation.getPropertyPath().toString());
            // Check that the failing validation constraint was ValidFoodNutrition (our Class-level constraint)
            assertEquals(ValidFoodNutrition.class,
                    violation.getConstraintDescriptor().getAnnotation().annotationType());
        }
    }

    @Test
    void acceptsFoodAtLiquidMassMaximum() {
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setNutritionBasis(NutritionBasis.PER_100_MILLILITERS);
        food.setProtein(BigDecimal.valueOf(50));
        food.setCarbs(BigDecimal.valueOf(50));
        food.setFats(BigDecimal.valueOf(50));
        food.setKcal((short) (100 * 4 + 50 * 9));

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            /* Act */
            Validator validator = factory.getValidator();
            // Apply the constraints for the Save group and returns a set of violations
            var violations = validator.validate(food, FoodDTO.Save.class);

            /* Assert */
            // Check that there were no violations
            assertTrue(violations.isEmpty(), violations::toString); // If isEmpty() returns true, the test passes. If it returns false, JUnit calls toString() and includes the result in the failure message.
        }
    }


    @Test
    void reportKcalErrorWhenEnergyIsAboveMaximum() {
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setProtein(BigDecimal.ZERO);
        food.setCarbs(BigDecimal.ZERO);
        food.setFats(BigDecimal.ZERO);
        food.setKcal((short) 901);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            /* Act */
            Validator validator = factory.getValidator();
            // Apply the constraints for the Save group and returns a set of violations
            var violations = validator.validate(food, FoodDTO.Save.class);

            /* Assert */
            // Check that there is exactly one violation
            assertEquals(1, violations.size());
            var violation = violations.iterator().next();
            // Attempt to retrieve the violation and check that it's property is "kcal"
            assertEquals("kcal", violation.getPropertyPath().toString());
            // Check that the failing validation constraint was Max
            assertEquals(Max.class,
                    violation.getConstraintDescriptor().getAnnotation().annotationType());
        }
    }

    @Test
    void reportKcalErrorWhenEnergyisBelowMinimum() {
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setProtein(BigDecimal.ZERO);
        food.setCarbs(BigDecimal.ZERO);
        food.setFats(BigDecimal.ZERO);
        food.setKcal((short) -1);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            /* Act */
            Validator validator = factory.getValidator();
            // Apply the constraints for the Save group and returns a set of violations
            var violations = validator.validate(food, FoodDTO.Save.class);

            /* Assert */
            // Check that there is exactly one violation
            assertEquals(1, violations.size());
            var violation = violations.iterator().next();
            // Attempt to retrieve the violation and check that it's property is "kcal"
            assertEquals("kcal", violation.getPropertyPath().toString());
            // Check that the failing validation constraint was Min
            assertEquals(Min.class,
                    violation.getConstraintDescriptor().getAnnotation().annotationType());
        }
    }

}
