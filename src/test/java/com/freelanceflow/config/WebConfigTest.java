package com.freelanceflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WebConfigTest {

    @Test
    void registersAuthInterceptor() {
        InterceptorRegistry registry = new InterceptorRegistry();
        new WebConfig(new AuthInterceptor()).addInterceptors(registry);
        List<?> interceptors = ReflectionTestUtils.invokeMethod(registry, "getInterceptors");
        assertNotNull(interceptors);
        assertEquals(1, interceptors.size());
    }
}
