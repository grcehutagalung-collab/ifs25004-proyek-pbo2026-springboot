package org.delcom.ifs25004springbootfreelanceflow;

import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25004springbootfreelanceflow.domain.Validator;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ValidatorTest {
    @Test void notBlank() {
        assertThrows(ValidationException.class, () -> Validator.notBlank(null, "X"));
        assertThrows(ValidationException.class, () -> Validator.notBlank("  ", "X"));
        assertEquals("a", Validator.notBlank(" a ", "X"));
    }

    @Test void positive() {
        assertThrows(ValidationException.class, () -> Validator.positive(null, "X"));
        assertThrows(ValidationException.class, () -> Validator.positive(BigDecimal.ZERO, "X"));
        assertEquals(BigDecimal.TEN, Validator.positive(BigDecimal.TEN, "X"));
    }

    @Test void required() {
        assertThrows(ValidationException.class, () -> Validator.required(null, "X"));
        assertEquals("a", Validator.required("a", "X"));
    }
}
