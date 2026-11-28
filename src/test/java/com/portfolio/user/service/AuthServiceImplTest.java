package com.portfolio.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.user.dto.AuthResponse;
import com.portfolio.user.dto.LoginRequest;
import com.portfolio.user.dto.RegisterRequest;
import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.entity.User;
import com.portfolio.user.exception.DuplicateResourceException;
import com.portfolio.user.exception.InvalidCredentialsException;
import com.portfolio.user.repository.UserRepository;
import com.portfolio.user.security.JwtService;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void shouldRegisterUserSuccessfully() {
        RegisterRequest request = new RegisterRequest("Alice", "Alice@Example.com", "Strong@1");
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepository.existsByNameIgnoreCase("Alice")).thenReturn(false);
        when(passwordEncoder.encode("Strong@1")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            u.setCreatedDate(LocalDateTime.now());
            return u;
        });

        UserResponse response = authService.register(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Alice");
        assertThat(response.email()).isEqualTo("alice@example.com");
        verify(passwordEncoder).encode("Strong@1");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldThrowConflictWhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest("Alice", "alice@example.com", "Strong@1");
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Email is already registered");
    }

    @Test
    void shouldThrowConflictWhenNameAlreadyExists() {
        RegisterRequest request = new RegisterRequest("Alice", "alice@example.com", "Strong@1");
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepository.existsByNameIgnoreCase("Alice")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Username is already taken");
    }

    @Test
    void shouldAuthenticateAndReturnJwtOnLogin() {
        LoginRequest request = new LoginRequest("ALICE@example.com", "Strong@1");
        User user = new User(1L, "Alice", "alice@example.com", "bcrypt-hash", LocalDateTime.now());
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.login(request);

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("alice@example.com");
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void shouldThrowInvalidCredentialsWhenAuthenticationFails() {
        LoginRequest request = new LoginRequest("alice@example.com", "Wrong@123");
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void shouldPropagateDatabaseFailureOnSave() {
        RegisterRequest request = new RegisterRequest("Alice", "alice@example.com", "Strong@1");
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepository.existsByNameIgnoreCase("Alice")).thenReturn(false);
        when(passwordEncoder.encode("Strong@1")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class)))
                .thenThrow(new DataAccessResourceFailureException("DB down"));

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DataAccessResourceFailureException.class);
    }
}
