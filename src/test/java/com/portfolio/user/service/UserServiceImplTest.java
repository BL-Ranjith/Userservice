package com.portfolio.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.entity.User;
import com.portfolio.user.exception.ResourceNotFoundException;
import com.portfolio.user.repository.UserRepository;
import com.portfolio.user.security.UserPrincipal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void shouldReturnUserWhenOwnerRequestsOwnId() {
        User user = new User(1L, "Alice", "alice@example.com", "hash", LocalDateTime.now());
        UserPrincipal principal = new UserPrincipal(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getUserById(1L, auth);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo("alice@example.com");
    }

    @Test
    void shouldReturnUserForInternalServiceCall() {
        User user = new User(5L, "Bob", "bob@example.com", "hash", LocalDateTime.now());
        Authentication internalAuth = new UsernamePasswordAuthenticationToken(
                "internal-service", null, List.of(new SimpleGrantedAuthority("ROLE_INTERNAL")));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getUserById(5L, internalAuth);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.email()).isEqualTo("bob@example.com");
    }

    @Test
    void shouldThrowAccessDeniedWhenRequestingAnotherUsersId() {
        User user = new User(1L, "Alice", "alice@example.com", "hash", LocalDateTime.now());
        UserPrincipal principal = new UserPrincipal(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        assertThatThrownBy(() -> userService.getUserById(2L, auth))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldThrowNotFoundWhenUserDoesNotExist() {
        Authentication internalAuth = new UsernamePasswordAuthenticationToken(
                "internal-service", null, List.of(new SimpleGrantedAuthority("ROLE_INTERNAL")));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(99L, internalAuth))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldReturnCurrentUserProfile() {
        User user = new User(1L, "Alice", "alice@example.com", "hash", LocalDateTime.now());
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));

        UserResponse response = userService.getCurrentUserProfile("alice@example.com");

        assertThat(response.name()).isEqualTo("Alice");
    }
}
