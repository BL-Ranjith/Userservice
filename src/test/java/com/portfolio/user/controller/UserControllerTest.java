package com.portfolio.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portfolio.user.config.SecurityConfig;
import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.entity.User;
import com.portfolio.user.exception.ResourceNotFoundException;
import com.portfolio.user.security.CustomUserDetailsService;
import com.portfolio.user.security.JwtAuthenticationFilter;
import com.portfolio.user.security.JwtService;
import com.portfolio.user.security.UserPrincipal;
import com.portfolio.user.service.UserService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void shouldReturnUnauthorizedWhenNoTokenProvided() throws Exception {
        mockMvc.perform(get("/api/users/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void shouldReturnCurrentUserProfile() throws Exception {
        UserPrincipal principal = new UserPrincipal(
                new User(1L, "Alice", "alice@example.com", "hash", LocalDateTime.now()));
        when(userService.getCurrentUserProfile("alice@example.com"))
                .thenReturn(new UserResponse(1L, "Alice", "alice@example.com", LocalDateTime.now()));

        mockMvc.perform(get("/api/users/profile").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void shouldReturnUserByIdWhenAuthorized() throws Exception {
        UserPrincipal principal = new UserPrincipal(
                new User(1L, "Alice", "alice@example.com", "hash", LocalDateTime.now()));
        when(userService.getUserById(eq(1L), any()))
                .thenReturn(new UserResponse(1L, "Alice", "alice@example.com", LocalDateTime.now()));

        mockMvc.perform(get("/api/users/1").with(user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void shouldReturnForbiddenWhenAccessingAnotherUser() throws Exception {
        UserPrincipal principal = new UserPrincipal(
                new User(1L, "Alice", "alice@example.com", "hash", LocalDateTime.now()));
        when(userService.getUserById(eq(2L), any()))
                .thenThrow(new AccessDeniedException("Forbidden"));

        mockMvc.perform(get("/api/users/2").with(user(principal)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnNotFoundWhenMissingUser() throws Exception {
        UserPrincipal principal = new UserPrincipal(
                new User(1L, "Alice", "alice@example.com", "hash", LocalDateTime.now()));
        when(userService.getUserById(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException("User not found"));

        mockMvc.perform(get("/api/users/99").with(user(principal)))
                .andExpect(status().isNotFound());
    }
}
