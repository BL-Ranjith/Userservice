package com.portfolio.user.security.oauth2;

import java.util.Map;

public class OAuth2UserInfo {

    private final String registrationId;
    private final Map<String, Object> attributes;

    public OAuth2UserInfo(String registrationId, Map<String, Object> attributes) {
        this.registrationId = registrationId;
        this.attributes = attributes;
    }

    public String getId() {
        if ("google".equalsIgnoreCase(registrationId)) {
            return (String) attributes.get("sub");
        } else if ("github".equalsIgnoreCase(registrationId)) {
            Object id = attributes.get("id");
            return id != null ? String.valueOf(id) : null;
        }
        return (String) attributes.get("id");
    }

    public String getName() {
        if ("github".equalsIgnoreCase(registrationId)) {
            String name = (String) attributes.get("name");
            return name != null ? name : (String) attributes.get("login");
        }
        return (String) attributes.get("name");
    }

    public String getEmail() {
        return (String) attributes.get("email");
    }

    public String getImageUrl() {
        if ("google".equalsIgnoreCase(registrationId)) {
            return (String) attributes.get("picture");
        } else if ("github".equalsIgnoreCase(registrationId)) {
            return (String) attributes.get("avatar_url");
        }
        return (String) attributes.get("picture");
    }

    public Map<String, Object> getAttributes() {
        return attributes;
    }

    public String getRegistrationId() {
        return registrationId;
    }
}
