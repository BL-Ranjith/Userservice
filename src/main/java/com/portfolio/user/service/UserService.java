package com.portfolio.user.service;

import com.portfolio.user.dto.CreateAdminRequest;
import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.dto.UpdateUserRequest;
import com.portfolio.user.entity.Role;
import java.util.List;
import org.springframework.security.core.Authentication;

public interface UserService {

    UserResponse getUserById(Long id, Authentication authentication);

    UserResponse getCurrentUserProfile(String authHeader);

    /**
     * Update the profile of the user identified by the JWT token.
     * The token is passed in the Authorization header ("Bearer <token>").
     */
    UserResponse updateUserProfileFromAuthHeader(String authHeader, UpdateUserRequest request);

    List<UserResponse> getAllUsers(String name, String email);

    UserResponse updateUserRole(Long id, Role role);

    UserResponse updateUserByAdmin(Long id, String name, String email, Role role);

    void softDeleteUser(Long id);

    UserResponse createUserBySuperAdmin(CreateAdminRequest request);
}
