package com.freelanceflow;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class FreelanceFlowApplicationTest {

    @Test
    void mainDelegatesToSpringApplication() {
        String[] args = {"--spring.main.banner-mode=off"};
        try (MockedStatic<SpringApplication> spring = Mockito.mockStatic(SpringApplication.class)) {
            FreelanceFlowApplication.main(args);
            spring.verify(() -> SpringApplication.run(FreelanceFlowApplication.class, args));
        }
    }

    @Test
    void canBeInstantiated() {
        assertNotNull(new FreelanceFlowApplication());
    }
}
