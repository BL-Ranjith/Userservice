package com.portfolio.user.security.oauth2;

import com.portfolio.user.entity.AuthProvider;
import com.portfolio.user.entity.User;
import com.portfolio.user.repository.UserRepository;
import com.portfolio.user.repository.UserRepositoryCustom;
import com.portfolio.user.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2AuthenticationSuccessHandler.class);

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final UserRepositoryCustom userRepositoryCustom;
    private final String redirectUri;

    public OAuth2AuthenticationSuccessHandler(
            JwtService jwtService,
            UserRepository userRepository,
            UserRepositoryCustom userRepositoryCustom,
            @Value("${app.oauth2.redirect-uri:http://localhost:3000/oauth2/redirect}") String redirectUri) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.userRepositoryCustom = userRepositoryCustom;
        this.redirectUri = redirectUri;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {

        OAuth2AuthenticationToken authToken = (OAuth2AuthenticationToken) authentication;
        OAuth2User oAuth2User = authToken.getPrincipal();
        String registrationId = authToken.getAuthorizedClientRegistrationId();

        OAuth2UserInfo userInfo = new OAuth2UserInfo(registrationId, oAuth2User.getAttributes());

        String email = userInfo.getEmail();
        if (email == null || email.isBlank()) {
            log.error("Email not found from OAuth2 provider={}", registrationId);
            String errorUrl = UriComponentsBuilder.fromUriString(redirectUri)
                    .queryParam("error", "Email not provided by OAuth provider")
                    .build().toUriString();
            getRedirectStrategy().sendRedirect(request, response, errorUrl);
            return;
        }

        User user = processOAuth2User(registrationId, userInfo);
        String token = jwtService.generateToken(user);

        log.info("OAuth2 login successful for email={} provider={}", user.getEmail(), registrationId);

        String targetUrl = UriComponentsBuilder.fromUriString(redirectUri)
                .queryParam("token", token)
                .build().toUriString();

        clearAuthenticationAttributes(request);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }

    private User processOAuth2User(String registrationId, OAuth2UserInfo userInfo) {
        String email = userInfo.getEmail().trim().toLowerCase();
        Optional<User> userOptional = userRepositoryCustom.findByEmailIgnoreCase(email);

        AuthProvider provider = "github".equalsIgnoreCase(registrationId) ? AuthProvider.GITHUB : AuthProvider.GOOGLE;

        if (userOptional.isPresent()) {
            User existingUser = userOptional.get();
            boolean updated = false;

            if (userInfo.getImageUrl() != null && !userInfo.getImageUrl().equals(existingUser.getImageUrl())) {
                existingUser.setImageUrl(userInfo.getImageUrl());
                updated = true;
            }
            if (existingUser.getProviderId() == null && userInfo.getId() != null) {
                existingUser.setProviderId(userInfo.getId());
                updated = true;
            }

            return updated ? userRepositoryCustom.save(existingUser) : existingUser;
        } else {
            User newUser = new User();
            newUser.setEmail(email);
            newUser.setProvider(provider);
            newUser.setProviderId(userInfo.getId());
            newUser.setImageUrl(userInfo.getImageUrl());

            String baseName = userInfo.getName();
            if (baseName == null || baseName.isBlank()) {
                baseName = email.split("@")[0];
            }
            baseName = baseName.trim();

            String uniqueName = baseName;
            int counter = 1;
            while (userRepository.existsByNameIgnoreCase(uniqueName)) {
                uniqueName = baseName + "_" + counter++;
            }
            newUser.setName(uniqueName);

            return userRepository.save(newUser);
        }
    }
}