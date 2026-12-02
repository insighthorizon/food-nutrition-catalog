package io.github.insighthorizon.foodnutritioncatalog.controllers;

import org.springframework.data.domain.Page;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import io.github.insighthorizon.foodnutritioncatalog.models.dto.FoodDTO;
import io.github.insighthorizon.foodnutritioncatalog.models.dto.mappers.FoodMapper;
import io.github.insighthorizon.foodnutritioncatalog.models.exceptions.FoodNotFoundException;
import io.github.insighthorizon.foodnutritioncatalog.models.services.FoodService;

/**
 * Specifies how to handle http requests at "/foods/**" URL addresses.
 */
@Controller
@RequestMapping("/foods")
public class FoodsController {

    /**
     * Constructor used by Spring IoC container to instantiate this class and
     * to inject dependencies (via constructor parameters).
     * This class has only one constructor, so no @Autowired annotation needed.
     * @param foodService instance provided by dependency injection
     * @param foodMapper instance provided by dependency injection
     */
    public FoodsController(FoodService foodService, FoodMapper foodMapper) {
        this.foodService = foodService;
        this.foodMapper = foodMapper;
    }

    /**
     * The controller interacts with the model (persistent data) through service (MVC);
     */
    private final FoodService foodService;

    /**
     * For converting between FoodEntity and FoodDTO and updating one based on the other;
     */
    private final FoodMapper foodMapper;

    /**
     * Handles GET requests at "/foods" URL by attempting to load a requested page of foods from the database
     * and subsequently rendering those in /foods/index.html template;
     * Informs the client if no foods were found.
     * @param sortAttribute Food attribute by which to sort displayed foods;
     *                      Passed as URL parameter (@RequestParam).
     * @param sortDirection {@code asc} for ascending order or {@code desc} for descending order
     * @param searchedFoodName Substring required in food name of all foods being displayed;
     *                         (Empty string is substring of every string);
     *                         Passed as URL parameter (@RequestParam).
     * @param currentPageNumber Number of the requested page;
     *                          Passed as URL parameter (@RequestParam).
     * @param model Data being exposed to the view. Contains the list of displayed foods and more.
     * @return Reference to the /foods/index.html template.
     */
    @GetMapping
    public String renderIndex(
            @RequestParam(value = "sort", required = false) String sortAttribute,
            @RequestParam(value = "direction", defaultValue = "asc") String sortDirection,
            @RequestParam(name = "search", defaultValue = "") String searchedFoodName,
            @RequestParam(name = "page", defaultValue = "1") int currentPageNumber,
            Model model) {

        final int PAGE_SIZE = 10; // max size of one page for pagination in food entries
        if (sortAttribute == null) {
            sortAttribute = "foodId";
        }
        sortDirection = "desc".equalsIgnoreCase(sortDirection) ? "desc" : "asc";

        Page<FoodDTO> foodsPage = foodService.getPage(
                currentPageNumber, PAGE_SIZE, searchedFoodName, sortAttribute, sortDirection);

        // making data avaiable to the template (view)
        model.addAttribute("foods", foodsPage.getContent());
        model.addAttribute("currentPageNumber", foodsPage.getNumber() + 1);
        model.addAttribute("totalPages", foodsPage.getTotalPages());
        model.addAttribute("searchedName", searchedFoodName);
        model.addAttribute("sortAttribute", sortAttribute);
        model.addAttribute("sortDirection", sortDirection);

        return "/pages/foods/index";
    }

    /**
     * Handles GET request at "/foods/create" URL by rendering the /foods/create.html tempalte;
     * Action available only to the authenticated users with role "ROLE_USER" or "ROLE_ADMIN" (@Secured).
     * @param foodDTO Either empty or data previously entered by the user, now to be rendered in the template;
     *                It will be non-empty only if validation in previous create attempt failed;
     *                DTO is data not yet saved in database or a copy of actual database entry;
     *                (@ModelAttribute makes it avaiable in the view template.)
     * @return Reference to the /foods/create.html tempalte.
     */
    @Secured({"ROLE_USER", "ROLE_ADMIN"})
    @GetMapping("create")
    public String renderCreateForm(@ModelAttribute FoodDTO foodDTO) {
        return "/pages/foods/create";
    }

    /**
     * Handles POST request at "/foods/create" URL by creating a new food entry
     * if the provided food data was validated without errors and informs the client about the result;
     * Spring binds the form fields to the DTO, then {@link Validated} selects the {@link FoodDTO.Save}
     * group sequence. Spring records binding and validation errors in {@link BindingResult}.
     * Action available only to authenticated users with role "ROLE_USER" or "ROLE_ADMIN" (@Secured).
     * @param foodDTO ModelAttribute exposes the food data to the rendered template (view). New food data provided by the user;
     *                DTO is data not yet saved in database or a copy of actual database entry;
     *                (@ModelAttribute makes it avaiable in the view template, so that user modify it.)
     * @param result Result of validation.
     * @param redirectAttributes Will contain result message sent to the template this method may redirect to.
     * @return Redirection to "/foods" URL or reference to template to render.
     * @see <a href="https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/modelattrib-method-args.html">Spring MVC examples of form binding, validation, and BindingResult</a>
     * @see <a href="https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/validation/annotation/Validated.html">Spring API for selecting validation groups with @Validated</a>
     */
    @Secured({"ROLE_USER", "ROLE_ADMIN"})
    @PostMapping("create")
    public String create(
            @Validated(FoodDTO.Save.class) @ModelAttribute FoodDTO foodDTO,
            BindingResult result,
            RedirectAttributes redirectAttributes
    ) {
        if (result.hasErrors()) // check for validation errors
            return renderCreateForm(foodDTO); // The form reads the error messages from BindingResult.

        foodService.create(foodDTO);

        // A new food entry was created, produce an appropriate response to the client.
        redirectAttributes.addFlashAttribute("success", "Food created.");
        return "redirect:/foods";
    }

    /**
     * Handles GET request at "/foods/edit/{foodId}" URL address by rendering the
     * /foods/edit.thml template (edit form);
     * The URL contains the foodID as a path variable (@PathVariable);
     * (@ModelAttribute exposes the food data to the rendered template (view).)
     * Action available only to authenticated users with role "ROLE_ADMIN" (@Secured).
     * @param foodId ID of the edited food.
     * @param foodDTO The food data being edited.
     *                DTO is data not yet saved in database or a copy of actual database entry.
     * @return Reference to the /foods/edit.html template.
     * @throws FoodNotFoundException handled by {@link #handleFoodNotFoundException(RedirectAttributes)}
     */
    @Secured("ROLE_ADMIN") // editing will be available only for admin accounts
    @GetMapping("edit/{foodId}")
    public String renderEditForm(
            @PathVariable(value = "foodId") long foodId,
            @ModelAttribute FoodDTO foodDTO
    ) throws FoodNotFoundException {
        FoodDTO fetchedFood = foodService.getById(foodId); // can throw FoodNotFoundException
        foodMapper.updateFoodDTO(fetchedFood, foodDTO);

        return "/pages/foods/edit";
    }

    /**
     * Handles PUT request at "/foods/edit/{foodId}" URL address by editing the food entry in the database
     * based on the foodDTO if it was validated without errors and informs the client about the result.
     * {@link Validated} selects the same {@link FoodDTO.Save} group sequence as the create handler.
     * The URL contains the id of the food as a path variable (@PathVariable).
     * (@ModelAttribute exposes the food data to the rendered template (view).)
     * Action available only to authenticated users with role "ROLE_ADMIN" (@Secured).
     * @param foodId ID of the edited food.
     * @param foodDTO The food data being edited.
     * @param result Result of validation.
     * @param model Supplies the food ID for the form action when validation fails.
     * @param redirectAttributes Will contain result message sent to the template this method may redirect to.
     * @return Reference to /foods/edit.html template or redirection to "/foods" URL.
     * @throws FoodNotFoundException handled by {@link #handleFoodNotFoundException(RedirectAttributes)}
     */
    @Secured("ROLE_ADMIN") // editing will be available only for admin accounts
    @PutMapping("edit/{foodId}")
    public String edit(
            @PathVariable("foodId") long foodId,
            @Validated(FoodDTO.Save.class) @ModelAttribute FoodDTO foodDTO,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes
    ) throws FoodNotFoundException{
        if (result.hasErrors()) {
            // Redisplay the submitted values and their errors so the user can correct them.
            model.addAttribute("foodId", foodId);
            return "/pages/foods/edit";
        }

        foodDTO.setFoodId(foodId);
        foodService.edit(foodDTO); // can throw FoodNotFoundException

        // A food entry was edited, produce an appropriate response to the client.
        redirectAttributes.addFlashAttribute("success", "Food updated.");
        return "redirect:/foods";
    }

    /**
     * Handles DELETE request at the "/foods/detete/{foodId}" URL address by attempting to delete
     * the food with given id from the database;
     * The URL contains the id of the food as a path variable (@PathVariable).
     * @param foodId ID of the food being deleted
     * @param redirectAttributes Will contain the result message sent to template through redirection.
     * @return Redirection to "/foods" URL.
     * @throws FoodNotFoundException handled by {@link #handleFoodNotFoundException(RedirectAttributes)}
     */
    @Secured("ROLE_ADMIN") // deleting available only to admin accounts
    @DeleteMapping("delete/{foodId}")
    public String deleteFood(@PathVariable("foodId") long foodId,
                             RedirectAttributes redirectAttributes) throws FoodNotFoundException {
        foodService.remove(foodId); // can throw FoodNotFoundException

        // The food entry was succesfuly deleted, report that to the client.
        redirectAttributes.addFlashAttribute("success", "Food deleted.");
        return "redirect:/foods";
    }

    /**
     * Handles the exception when database fails to find the food entry being requested by
     * rendering the error response in the "/foods" page. This exception may occur when the entry which
     * one client attempts to access is already deleted by another client.
     * @param redirectAttributes Will contain the error message sent to the client.
     * @return Redirection to the "/foods" URL.
     */
    @ExceptionHandler({FoodNotFoundException.class})
    public String handleFoodNotFoundException (RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "Food not found.");
        return "redirect:/foods";
    }

}
