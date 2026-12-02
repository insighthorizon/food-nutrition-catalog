package io.github.insighthorizon.foodnutritioncatalog.models.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FoodDTOValidationTest {

    @Test
    void reportsKcalErrorWhenEnergyIsBelowMacroMinimum() {
        // Arrange: 10 g of each macro gives a minimum of 153 kcal.
        FoodDTO food = new FoodDTO();
        food.setName("Example food");
        food.setProtein(BigDecimal.TEN);
        food.setCarbs(BigDecimal.TEN);
        food.setFats(BigDecimal.TEN);
        food.setKcal((short) 152);

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            // Act
            Validator validator = factory.getValidator();
            var violations = validator.validate(food, FoodDTO.Save.class);

            // Assert
            assertEquals(1, violations.size());
            assertEquals("kcal", violations.iterator().next().getPropertyPath().toString());
        }
    }
}
