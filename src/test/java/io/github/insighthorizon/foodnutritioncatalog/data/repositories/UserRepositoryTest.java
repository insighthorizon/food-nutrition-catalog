package io.github.insighthorizon.foodnutritioncatalog.data.repositories;

import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import(PostgresTestConfiguration.class)
public class UserRepositoryTest {
        /*
 Save one valid user, then try saving a second user with the same email. Assert DataIntegrityViolationException from the duplicate save. That verifies the database rule your service unit test currently simulates. UserEntity.java
     */
    @Test
    void rejectsDuplicateEmail() {

    }


}
