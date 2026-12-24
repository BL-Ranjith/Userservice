package com.portfolio.user.security;

import com.portfolio.user.entity.User;
import com.portfolio.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(CustomUserDetailsService.class);

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> {
                    log.debug("User lookup failed for email: {}", email);
                    return new UsernameNotFoundException("User not found with email: " + email);
                });
        if (user.isDeleted()) {
            log.debug("User account is soft-deleted: {}", email);
            throw new UsernameNotFoundException("User account has been deleted: " + email);
        }
        return new UserPrincipal(user);
    }
}
