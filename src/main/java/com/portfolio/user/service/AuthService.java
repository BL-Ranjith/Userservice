package com.portfolio.user.service;

import com.portfolio.user.dto.AuthResponse;
import com.portfolio.user.dto.LoginRequest;
import com.portfolio.user.dto.RegisterRequest;
import com.portfolio.user.dto.UserResponse;

public interface AuthService {

    UserResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
