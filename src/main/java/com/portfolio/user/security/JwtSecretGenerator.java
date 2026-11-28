package com.portfolio.user.security;

import java.security.SecureRandom;
import java.util.Base64;

public class JwtSecretGenerator {

    public static void main(String[] args) {

        byte[] secret = new byte[32];

        new SecureRandom().nextBytes(secret);

        String jwtSecret = Base64.getEncoder()
                .encodeToString(secret);

        System.out.println("JWT Secret Key: " + jwtSecret);
    }
}
