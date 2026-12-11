package io.github.insighthorizon.foodnutritioncatalog.data.repositories;

import io.github.insighthorizon.foodnutritioncatalog.data.entities.UserEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@Import(PostgresTestConfiguration.class)
public class UserRepositoryTest {

    // Use real repository supplied by spring.
    @Autowired
    private UserRepository userRepository;


    @Test
    void rejectsDuplicateEmail() {
        // Save one valid user.
        String duplicatedEmail = "email@address.com";
        UserEntity user0 = new UserEntity();
        user0.setEmail(duplicatedEmail);
        user0.setPassword("blabla");
        user0.setAdmin(false);
        userRepository.save(user0);
        // Then try saving a second user with the same email.
        UserEntity user1 = new UserEntity();
        user1.setEmail(duplicatedEmail);
        user1.setPassword("blabla");
        user1.setAdmin(false);

        // Assert DataIntegrityViolationException from the duplicate save.
        assertThrows(DataIntegrityViolationException.class,
                () -> userRepository.save(user1));

    }


}
