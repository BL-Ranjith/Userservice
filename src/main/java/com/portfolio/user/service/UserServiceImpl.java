package com.portfolio.user.service;

import com.portfolio.user.dto.UserResponse;
import com.portfolio.user.entity.User;
import com.portfolio.user.exception.ResourceNotFoundException;
import com.portfolio.user.repository.UserRepository;
import com.portfolio.user.security.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserResponse getUserById(Long id, Authentication authentication) {
        authorizeUserAccess(id, authentication);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        log.debug("Fetched user details for id={}", id);
        return UserResponse.fromEntity(user);
    }

    @Override
    public UserResponse getCurrentUserProfile(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found for email: " + email));
        log.debug("Fetched current profile for user id={}", user.getId());
        return UserResponse.fromEntity(user);
    }

    private void authorizeUserAccess(Long requestedId, Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication context is missing");
        }

        boolean isInternal = authentication.getAuthorities().stream()
                .anyMatch(auth -> "ROLE_INTERNAL".equals(auth.getAuthority()));
        if (isInternal) {
            return;
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof UserPrincipal userPrincipal && requestedId.equals(userPrincipal.getId())) {
            return;
        }

        throw new AccessDeniedException("You are not authorized to access user id: " + requestedId);
    }
}
