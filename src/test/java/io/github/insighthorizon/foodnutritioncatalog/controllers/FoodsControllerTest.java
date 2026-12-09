package io.github.insighthorizon.foodnutritioncatalog.controllers;

import io.github.insighthorizon.foodnutritioncatalog.configuration.ApplicationSecurityConfig;
import io.github.insighthorizon.foodnutritioncatalog.models.dto.mappers.FoodMapper;
import io.github.insighthorizon.foodnutritioncatalog.models.services.FoodService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/*
Web integration tests.
Tests: Spring MVC request binding, validation, and the controller.
 */
@WebMvcTest(FoodsController.class)
//@Import tells Spring to include ApplicationSecurityConfig in its application context and process its configuration, including its @Bean methods and annotations such as @EnableMethodSecurity.
@Import(ApplicationSecurityConfig.class) // @WebMvcTest loads a limited part of your app. Importing ApplicationSecurityConfig brings in your security rules, including @EnableMethodSecurity, which makes the controller’s @Secured role checks run during the MockMvc tests.
public class FoodsControllerTest {

    @Autowired // prefer autowired for WebMvcTest (integration test)
    private MockMvc mockMvc;

    @MockitoBean
    private FoodService foodService;

    @MockitoBean
    private FoodMapper foodMapper;

    /*
    Submit the 152 kcal case as a regular user with a valid CSRF token.
    - Check that the create form comes back with a kcal field error and that foodService.create(...) was never called.
     */
    @Test
    void redisplaysCreateFormWhenEnergyIsBelowMinimum() throws Exception {
        // Think of MockMvc as the client for this test. You supply the same text fields the browser would submit
        // Arrange and act
        var result = mockMvc.perform(post("/foods/create")
                .with(user("learner@example.com").roles("USER"))
                .with(csrf()) // supplies a valid CSRF token for you. In the browser, the form submits that token
                .param("name", "Example food")
                .param("nutritionBasis", "PER_100_GRAMS")
                .param("protein", "10")
                .param("carbs", "10")
                .param("fats", "10")
                .param("kcal", "152"));

        // Assert
        result.andExpect(status().isOk())
                .andExpect(view().name("/pages/foods/create"))
                .andExpect(model().attributeHasFieldErrors("foodDTO", "kcal")); // check that it returns a form with kcal error

        verifyNoInteractions(foodService);

    }


    /*
    Regular user submits the same create form with 153 kcal
    - Expected result: Redirect to /foods and one call to foodService.create.
     */
    @Test
    void createFoodAndDisplayFoodsWhenFoodValid() throws Exception {
        // Arrange and act
        var result = mockMvc.perform(post("/foods/create")
                .with(user("learner@example.com").roles("USER"))
                .with(csrf())
                .param("name", "Example food")
                .param("nutritionBasis", "PER_100_GRAMS")
                .param("protein", "10")
                .param("carbs", "10")
                .param("fats", "10")
                .param("kcal", "153"));

        // Assert
        result.andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/foods"));

        verify(foodService).create(argThat(food ->
                food != null
                        && "Example food".equals(food.getName())
                        && food.getKcal() == 153
        ));
        // verify(foodService).create(any(FoodDTO.class));

    }


    /*
    Admin submits an invalid edit
    - Edit form comes back with a kcal error and no call to foodService.edit.
    */
    @Test
    void redisplayEditFromWhenEnergyIsBelowMinimum() throws Exception {
        // Arrange and act
        var result = mockMvc.perform(put("/foods/edit/5")
                .with(user("learner@example.com").roles("ADMIN"))
                .with(csrf())
                .param("name", "Example food")
                .param("nutritionBasis", "PER_100_GRAMS")
                .param("protein", "10")
                .param("carbs", "10")
                .param("fats", "10")
                .param("kcal", "152"));

        // Assert
        result.andExpect(status().isOk())
                .andExpect(view().name("/pages/foods/edit"))
                .andExpect(model().attributeHasFieldErrors("foodDTO", "kcal"))
                .andExpect(model().attribute("foodId", 5L));

        verifyNoInteractions(foodService);
    }

//Regular user tries to edit or delete
//- Each request returns 403 and makes no service call. Include a valid CSRF token so the 403 tests the role restriction.
@Test
void forbidsEditByRegularUser() throws Exception {
    // Arrange and act
    var result = mockMvc.perform(put("/foods/edit/{foodId}", 42L) // MockMvc substitutes 42 into the URL
            .with(user("learner@example.com").roles("USER"))
            .with(csrf())
            .param("name", "Example food")
            .param("nutritionBasis", "PER_100_GRAMS")
            .param("protein", "10")
            .param("carbs", "10")
            .param("fats", "10")
            .param("kcal", "170"));

    // Assert
    result.andExpect(status().isForbidden());

    verifyNoInteractions(foodService);
}

    @Test
    void forbidsDeleteByRegularUser() throws Exception {
        // Arrange and act
        var result = mockMvc.perform(delete("/foods/delete/{foodId}", 42L) // MockMvc substitutes 42 into the URL
                .with(user("learner@example.com").roles("USER"))
                .with(csrf())
                .param("name", "Example food")
                .param("nutritionBasis", "PER_100_GRAMS")
                .param("protein", "10")
                .param("carbs", "10")
                .param("fats", "10")
                .param("kcal", "170"));

        // Assert
        result.andExpect(status().isForbidden());

        verifyNoInteractions(foodService);
    }

//Admin submits a valid edit or delete
//- Each request redirects to /foods and calls the corresponding service with the requested food ID.
    @Test
    void editAFoodAndDisplayFoodsOnValidRequest() throws Exception {
        // Arrange and act
        var result = mockMvc.perform(put("/foods/edit/{foodId}", 5L)
                .with(user("learner@example.com").roles("ADMIN"))
                .with(csrf())
                .param("name", "Example food")
                .param("nutritionBasis", "PER_100_GRAMS")
                .param("protein", "10")
                .param("carbs", "10")
                .param("fats", "10")
                .param("kcal", "170"));

        // Assert
        result.andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/foods"));

        verify(foodService).edit(argThat(food ->
                food != null
                        && "Example food".equals(food.getName())
                        && food.getKcal() == 170
                        && food.getFoodId() == 5L
        ));
    }

    @Test
    void deleteAFoodAndDisplayFoodsOnValidRequest() throws Exception {
        // Arrange and act
        var result = mockMvc.perform(delete("/foods/delete/{foodId}", 5L)
                .with(user("learner@example.com").roles("ADMIN"))
                .with(csrf())
                .param("name", "Example food")
                .param("nutritionBasis", "PER_100_GRAMS")
                .param("protein", "10")
                .param("carbs", "10")
                .param("fats", "10")
                .param("kcal", "170"));

        // Assert
        result.andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/foods"));

        verify(foodService).remove(5L);
    }

}
