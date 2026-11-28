package com.portfolio.user.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.portfolio.user.entity.User;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void shouldSaveAndFindUserByEmailIgnoreCase() {
        User user = new User();
        user.setName("AliceTrader");
        user.setEmail("alice@example.com");
        user.setPassword("encoded-password");

        User saved = userRepository.saveAndFlush(user);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedDate()).isNotNull();

        Optional<User> found = userRepository.findByEmailIgnoreCase("ALICE@EXAMPLE.COM");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("AliceTrader");
        assertThat(userRepository.existsByEmailIgnoreCase("Alice@example.com")).isTrue();
        assertThat(userRepository.existsByNameIgnoreCase("alicetrader")).isTrue();
    }

    @Test
    void shouldEnforceUniqueEmailConstraint() {
        User first = new User();
        first.setName("UserOne");
        first.setEmail("dup@example.com");
        first.setPassword("encoded");
        userRepository.saveAndFlush(first);

        User second = new User();
        second.setName("UserTwo");
        second.setEmail("dup@example.com");
        second.setPassword("encoded");

        assertThatThrownBy(() -> userRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
