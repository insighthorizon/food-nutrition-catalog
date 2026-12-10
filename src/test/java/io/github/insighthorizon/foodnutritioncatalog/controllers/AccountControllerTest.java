package io.github.insighthorizon.foodnutritioncatalog.controllers;

import io.github.insighthorizon.foodnutritioncatalog.configuration.ApplicationSecurityConfig;
import io.github.insighthorizon.foodnutritioncatalog.data.entities.UserEntity;
import io.github.insighthorizon.foodnutritioncatalog.models.dto.UserDTO;
import io.github.insighthorizon.foodnutritioncatalog.models.exceptions.DuplicateEmailException;
import io.github.insighthorizon.foodnutritioncatalog.models.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/*
Web integration tests.
Tests: Spring MVC request binding, validation, and the controller.
 */
// We need to exclude autoconfiguration of UserDetailsService: Otherwise the fallback inMemoryUserDetailsManager woudl get used insed of the mocked UserService for login
@WebMvcTest(controllers = AccountController.class, excludeAutoConfiguration = UserDetailsServiceAutoConfiguration.class)
@Import({ApplicationSecurityConfig.class})
public class AccountControllerTest {
    @Autowired
    MockMvc mockMvc;

    // Use real encoder supplied by spring
    @Autowired
    PasswordEncoder passwordEncoder;

    @MockitoBean
    UserService userService;

    @Test
    void redisplaysRegistrationFormWhenEmailIsAlreadyUsed() throws Exception {
        // Arrange and act
        // Stub userService.create(...) to throw DuplicateEmailException using Mockito’s doThrow(...).when(...) because create returns void.
        doThrow(new DuplicateEmailException()).when(userService).create(any(UserDTO.class), anyBoolean());

        //Submit POST /account/register with csrf(), a valid email, and matching password and passwordConfirmation fields
        var result = mockMvc.perform(post("/account/register")
                .with(csrf()) // supplies a valid CSRF token for you. In the browser, the form submits that token
                .param("email", "hello@hello.com")
                .param("password", "12345")
                .param("passwordConfirmation", "12345"));

        // Assert
        // Expect 200, the /pages/account/register view, and an email field error on userDTO. AccountController.java
        result.andExpect(status().is2xxSuccessful())
                .andExpect(view().name("/pages/account/register"))
                .andExpect(model().attributeHasFieldErrors("userDTO", "email"))
                .andExpect(content().string(containsString("Email address already used."))); // searches HTML response body

    }


    @Test
    void authenticatesUserWithValidCredentials() throws Exception {
        // Arrange and act
        // Stub userService.loadUserByUsername(email) to return a UserEntity with that email and a password hashed by the app’s real PasswordEncoder.
        String email = "hello@hello.com";
        String password = "12456";
        UserEntity userEntity = new UserEntity();
        userEntity.setEmail(email);
        userEntity.setPassword(passwordEncoder.encode(password));
        userEntity.setAdmin(false);
        when(userService.loadUserByUsername(email)).thenReturn(userEntity);

        // Submit POST /account/login with csrf(), email, and the original plain-text password.
        var result = mockMvc.perform(post("/account/login")
                .with(csrf()) // supplies a valid CSRF token for you. In the browser, the form submits that token
                .param("email", email)
                .param("password", password));

        // Assert
        // Expect authenticated().withUsername(email) and redirectedUrl("/foods?login")
        result.andExpect(status().is3xxRedirection())
                .andExpect(authenticated().withUsername(email))
                .andExpect(redirectedUrl("/foods?login"));

    }

    /*
    This verifies that knowing a valid email alone is insufficient to sign in.
     */
    @Test
    void redisplayLoginFormWhenWrongPasswordExistingEmail() throws Exception {
        // Arrange and act
        String email = "hello@hello.com";
        String rightPassword = "123456";
        String wrongPassword = "wrong-password";
        // ! Spring Security first searches for the user entity and then compares the passwords.
        UserEntity userEntity = new UserEntity();
        userEntity.setEmail(email);
        userEntity.setPassword(passwordEncoder.encode(rightPassword));
        userEntity.setAdmin(false);
        when(userService.loadUserByUsername(email)).thenReturn(userEntity);

        // Submit POST /account/login with csrf(), email, and a different password
        var result = mockMvc.perform(post("/account/login")
                .with(csrf()) // supplies a valid CSRF token for you. In the browser, the form submits that token
                .param("email", email)
                .param("password", wrongPassword));

        // Assert
        // Expect unauthenticated() and redirectedUrl("/accoutn/loign?error")
        result.andExpect(status().is3xxRedirection())
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/account/login?error"));
        // We can additionally check what is there on GET after redirect.
        mockMvc.perform(get("/account/login?error"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Invalid email or password."))); // Check the content of HTML response.

    }


    /*
    This checks that the registration route always requests a regular account.
     */
    @Test
    void createsRegularUserWhenInfoAccepted() throws Exception {
        // Arrange and act
        // Submit valid registration fields
        var result = mockMvc.perform(post("/account/register")
                .with(csrf()) // supplies a valid CSRF token for you. In the browser, the form submits that token
                .param("email", "hello@hello.com")
                .param("password", "12345")
                .param("passwordConfirmation", "12345"));

        // Assert
        // Expect a redirect to /account/login
        result.andExpect(status().is3xxRedirection())
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/account/login"))
                .andExpect(flash().attribute("success", "Succesfully registered."));

        var session = (MockHttpSession) result.andReturn().getRequest().getSession(false);
        mockMvc.perform(get("/account/login").session(session))
                .andExpect(content().string(containsString("Succesfully registered.")));

        // Verify that the controller calls creation of the user
        verify(userService).create(any(UserDTO.class), eq(false));
    }

}
