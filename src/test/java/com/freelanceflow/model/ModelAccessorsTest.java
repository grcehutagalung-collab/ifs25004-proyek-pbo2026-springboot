package com.freelanceflow.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ModelAccessorsTest {

    static Stream<Class<?>> models() {
        return Stream.of(Client.class, Invoice.class, InvoiceItem.class, Payment.class, Project.class, User.class);
    }

    @ParameterizedTest
    @MethodSource("models")
    void everySetterIsReflectedByItsGetter(Class<?> type) throws Exception {
        Object target = type.getDeclaredConstructor().newInstance();
        int checked = 0;
        for (PropertyDescriptor pd : Introspector.getBeanInfo(type, Object.class).getPropertyDescriptors()) {
            Method write = pd.getWriteMethod();
            Method read = pd.getReadMethod();
            if (write == null || read == null) {
                continue;
            }
            Object value = sample(pd.getPropertyType());
            write.invoke(target, value);
            assertEquals(value, read.invoke(target), type.getSimpleName() + "." + pd.getName());
            checked++;
        }
        assertTrue(checked > 0);
    }

    private static Object sample(Class<?> type) {
        if (type == Integer.class) return 7;
        if (type == String.class) return "sample";
        if (type == BigDecimal.class) return new BigDecimal("12.50");
        if (type == LocalDate.class) return LocalDate.of(2026, 1, 2);
        if (type == LocalDateTime.class) return LocalDateTime.of(2026, 1, 2, 3, 4);
        return fail("Tipe properti tidak didukung: " + type);
    }
}
