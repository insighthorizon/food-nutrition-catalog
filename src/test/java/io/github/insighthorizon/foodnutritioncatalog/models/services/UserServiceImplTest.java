package io.github.insighthorizon.foodnutritioncatalog.models.services;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import io.github.insighthorizon.foodnutritioncatalog.data.entities.UserEntity;
import io.github.insighthorizon.foodnutritioncatalog.data.repositories.UserRepository;
import io.github.insighthorizon.foodnutritioncatalog.models.dto.UserDTO;
import io.github.insighthorizon.foodnutritioncatalog.models.exceptions.DuplicateEmailException;
import io.github.insighthorizon.foodnutritioncatalog.models.exceptions.PasswordsNotEqualException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The tests cover the service’s main decisions: reject mismatched passwords, pass the encoded password to the repository, translate a failed save into a duplicate email error, and report an unknown email during lookup.
 */
class UserServiceImplTest {

    /**
     * {@code @Test} tells JUnit to run the method.
     * mock(...) creates a stand-in for a dependency. The service is a real object we construct with new. The repository mock records calls without connecting to PostgreSQL.
     * () -> service.create(user, false) gives JUnit an action to run. assertThrows runs it and checks the exception. The false is the service’s isAdmin argument.
     * verifyNoInteractions(repository) checks that the early rejection stopped the service before it touched persistence. {@see <a href="https://docs.junit.org/6.1.3/writing-tests/assertions.html">JUnit assertions guide<a/>}
     */
    @Test
    void rejectsRegistrationWhenPasswordsDoNotMatch() {
        // Arrange
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        UserServiceImpl service = new UserServiceImpl(repository, encoder);

        UserDTO user = new UserDTO();
        user.setEmail("learner@example.com");
        user.setPassword("first-password");
        user.setPasswordConfirmation("different-password");

        // Act and assert
        assertThrows(PasswordsNotEqualException.class,
                () -> service.create(user, false));
        verifyNoInteractions(repository);
        verifyNoInteractions(encoder); // verifyNoInteractions(repository, encoder);
    }

    @Test
    void reportsDuplicateEmailWhenRepositoryRejectsSave() {
        // Arrange
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        UserServiceImpl service = new UserServiceImpl(repository, encoder);

        UserDTO user = new UserDTO();
        user.setEmail("existing@example.com");
        user.setPassword("example-password");
        user.setPasswordConfirmation("example-password");
        when(encoder.encode(user.getPassword())).thenReturn("encoded-password");

        // Simulate the repository reporting a database constraint violation.
        when(repository.save(any(UserEntity.class)))
                .thenThrow(new DataIntegrityViolationException("Email already exists"));

        // Act and assert
        assertThrows(DuplicateEmailException.class, () -> service.create(user, false));
    }

    @Test
    void savesRegularUserWithEncodedPassword() throws PasswordsNotEqualException, DuplicateEmailException {
        // Arrange
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        UserServiceImpl service = new UserServiceImpl(repository, encoder);

        UserDTO user = new UserDTO();
        user.setEmail("new-user@example.com");
        user.setPassword("example-password");
        user.setPasswordConfirmation("example-password");
        String encodedPassword = "encoded-password";
        when(encoder.encode(user.getPassword())).thenReturn(encodedPassword);

        // Act
        service.create(user, false);

        // Assert: capture the actual entity passed to save() so we can inspect its fields.
        ArgumentCaptor<UserEntity> savedUser = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(savedUser.capture());

        UserEntity entity = savedUser.getValue();
        assertEquals(user.getEmail(), entity.getEmail());
        assertEquals(encodedPassword, entity.getPassword());
        assertFalse(entity.isAdmin());
    }

    @Test
    void throwsWhenLookingUpUnknownEmail() {
        // Arrange
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        UserServiceImpl service = new UserServiceImpl(repository, encoder);
        String email = "unknown@example.com";
        when(repository.findByEmail(email)).thenReturn(Optional.empty());

        // Act and assert
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername(email));
        verify(repository).findByEmail(email); // check that we looked up the right email
        // verify(repository) returns the same repository mock and tells Mockito to treat the next call on it as a verification
    }

    @Test
    void looksUpExistingEmail() {
        // Arrange
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        UserServiceImpl service = new UserServiceImpl(repository, encoder);
        String email = "known@example.com";
        UserEntity expectedUser = new UserEntity();
        when(repository.findByEmail(email)).thenReturn(Optional.of(expectedUser));

        // Act
        UserDetails actualUser = service.loadUserByUsername(email);

        // Assert
        assertEquals(expectedUser, actualUser);
        verify(repository).findByEmail(email); // check that we looked up the right email
    }

    @Test
    void savesAdminUserWithEncodedPassword() throws PasswordsNotEqualException, DuplicateEmailException {
        // Arrange
        UserRepository repository = mock(UserRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        UserServiceImpl service = new UserServiceImpl(repository, encoder);

        UserDTO user = new UserDTO();
        user.setEmail("new-user@example.com");
        user.setPassword("example-password");
        user.setPasswordConfirmation("example-password");
        String encodedPassword = "encoded-password";
        when(encoder.encode(user.getPassword())).thenReturn(encodedPassword);

        // Act
        service.create(user, true);

        // Assert: capture the actual entity passed to save() so we can inspect its fields.
        ArgumentCaptor<UserEntity> savedUser = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(savedUser.capture());

        UserEntity entity = savedUser.getValue();
        assertEquals(user.getEmail(), entity.getEmail());
        assertEquals(encodedPassword, entity.getPassword());
        assertTrue(entity.isAdmin());
    }


}
