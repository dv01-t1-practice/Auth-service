package team.anonyms.stockcalculator.authservice.dto.controller;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import team.anonyms.stockcalculator.authservice.dto.controller.admin.AllowedEmailToAddControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.auth.CredentialsControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.user.PasswordChangeControllerDto;
import team.anonyms.stockcalculator.authservice.dto.controller.user.UserToRegisterControllerDto;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControllerDtoValidationTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void closeValidatorFactory() {
        FACTORY.close();
    }

    @Test
    void acceptsValidCredentialsAndRegistrationData() {
        assertTrue(VALIDATOR.validate(new CredentialsControllerDto(
                "test@mail.com", "password123"
        )).isEmpty());
        assertTrue(VALIDATOR.validate(new UserToRegisterControllerDto(
                "test@mail.com", "password123"
        )).isEmpty());
        assertTrue(VALIDATOR.validate(new AllowedEmailToAddControllerDto("test@mail.com")).isEmpty());
    }

    @Test
    void rejectsMissingBlankAndMalformedEmail() {
        for (String email : new String[]{null, "", "not-an-email"}) {
            assertInvalidProperty(new CredentialsControllerDto(email, "password123"), "email");
            assertInvalidProperty(new UserToRegisterControllerDto(email, "password123"), "email");
            assertInvalidProperty(new AllowedEmailToAddControllerDto(email), "email");
        }
    }

    @Test
    void rejectsMissingBlankAndShortPassword() {
        for (String password : new String[]{null, "", "1234567"}) {
            assertInvalidProperty(new CredentialsControllerDto("test@mail.com", password), "password");
            assertInvalidProperty(new UserToRegisterControllerDto("test@mail.com", password), "password");
        }
    }

    @Test
    void rejectsTooLongNewPasswordAndEmail() {
        String longPassword = "p".repeat(129);
        assertInvalidProperty(new UserToRegisterControllerDto("test@mail.com", longPassword), "password");
        assertInvalidProperty(new PasswordChangeControllerDto("password123", longPassword), "newPassword");
        assertTrue(VALIDATOR.validate(new UserToRegisterControllerDto("test@mail.com", "p".repeat(128))).isEmpty());
        // A password at login is only compared with the stored one
        assertTrue(VALIDATOR.validate(new CredentialsControllerDto("test@mail.com", longPassword)).isEmpty());

        // Every part of the address is within its limits, but the whole is longer than 254 characters
        String longEmail = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(63) + ".ru";
        assertInvalidProperty(new UserToRegisterControllerDto(longEmail, "password123"), "email");
        assertInvalidProperty(new AllowedEmailToAddControllerDto(longEmail), "email");
    }

    @Test
    void acceptsPasswordChangeWithAnyCurrentAndLongNewPassword() {
        // The current password is only compared with the stored one, so its length is not checked
        assertTrue(VALIDATOR.validate(new PasswordChangeControllerDto("short", "password123")).isEmpty());
    }

    @Test
    void rejectsPasswordChangeWithoutCurrentOrWithShortNewPassword() {
        for (String password : new String[]{null, "", " "}) {
            assertInvalidProperty(new PasswordChangeControllerDto(password, "password123"), "currentPassword");
        }
        for (String password : new String[]{null, "", "1234567"}) {
            assertInvalidProperty(new PasswordChangeControllerDto("password123", password), "newPassword");
        }
    }

    private static void assertInvalidProperty(Object value, String property) {
        Set<ConstraintViolation<Object>> violations = VALIDATOR.validate(value);
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(
                violation -> property.equals(violation.getPropertyPath().toString())
        ));
    }
}
