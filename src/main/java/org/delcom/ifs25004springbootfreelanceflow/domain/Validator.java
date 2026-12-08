package org.delcom.ifs25004springbootfreelanceflow.domain;

import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import java.math.BigDecimal;

public final class Validator {
    private Validator() {}

    public static String notBlank(String value, String field) {
        if (value == null || value.isBlank()) throw new ValidationException(field + " wajib diisi");
        return value.trim();
    }

    public static BigDecimal positive(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0) throw new ValidationException(field + " harus lebih dari 0");
        return value;
    }

    public static <T> T required(T value, String field) {
        if (value == null) throw new ValidationException(field + " wajib diisi");
        return value;
    }
}
