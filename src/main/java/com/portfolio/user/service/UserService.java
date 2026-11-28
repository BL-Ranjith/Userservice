package com.portfolio.user.service;

import com.portfolio.user.dto.UserResponse;
import org.springframework.security.core.Authentication;

public interface UserService {

    UserResponse getUserById(Long id, Authentication authentication);

    UserResponse getCurrentUserProfile(String email);
}
