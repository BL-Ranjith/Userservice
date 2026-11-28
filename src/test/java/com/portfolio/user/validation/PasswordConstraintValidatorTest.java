package com.portfolio.user.validation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordConstraintValidatorTest {

    private final PasswordConstraintValidator validator = new PasswordConstraintValidator();

    @ParameterizedTest
    @ValueSource(strings = {
            "Strong@1",
            "Pass#123",
            "Valid$99",
            "Check%1A",
            "Power^2b",
            "Star*88Z",
            "Dash-12a",
            "Under_9Z"
    })
    void shouldAcceptValidPasswords(String password) {
        assertThat(validator.isValid(password, null)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "Ab@1234",          // shorter than 8
            "lowercase@1",      // missing uppercase
            "UPPERCASE@1",      // missing lowercase
            "NoDigits@Abc",     // missing digit
            "NoSpecial123",     // missing special char
            "WrongSpec!123",    // '!' is not in allowed set @#$%^*_-
            "Has Space@12"      // whitespace not allowed
    })
    void shouldRejectInvalidPasswords(String password) {
        assertThat(validator.isValid(password, null)).isFalse();
    }
}
