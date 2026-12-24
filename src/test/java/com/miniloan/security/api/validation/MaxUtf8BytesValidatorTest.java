package com.miniloan.security.api.validation;

import com.miniloan.security.api.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaxUtf8BytesValidatorTest {
    private final MaxUtf8BytesValidator validator = new MaxUtf8BytesValidator();

    @BeforeEach
    void initializeValidatorWithRegisterRequestConstraint() {
        MaxUtf8Bytes constraint = RegisterRequest.class.getRecordComponents()[3]
                .getAnnotation(MaxUtf8Bytes.class);
        assertNotNull(constraint);
        assertEquals(72, constraint.value());
        validator.initialize(constraint);
    }

    @Test
    void acceptsPasswordBelow72Utf8Bytes() {
        assertTrue(validator.isValid("x".repeat(71), null));
    }

    @Test
    void acceptsPasswordExactly72Utf8Bytes() {
        assertTrue(validator.isValid("x".repeat(72), null));
    }

    @Test
    void rejectsPasswordExceeding72Utf8Bytes() {
        assertFalse(validator.isValid("x".repeat(73), null));
    }

    @Test
    void rejectsMultibytePasswordWhenBytesExceedLimitButCharactersDoNot() {
        String password = "é".repeat(37);

        assertTrue(password.length() < 72);
        assertEquals(74, password.getBytes(StandardCharsets.UTF_8).length);
        assertFalse(validator.isValid(password, null));
    }

    @Test
    void acceptsNullBecauseNotBlankValidatesPresenceSeparately() {
        assertTrue(validator.isValid(null, null));
    }
}
