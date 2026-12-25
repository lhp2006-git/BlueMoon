package com.bluemoon;

import com.bluemoon.common.exception.GlobalExceptionHandler;
import com.bluemoon.config.SecurityConfig;
import com.bluemoon.security.JwtAuthenticationFilter;
import com.bluemoon.security.JwtProperties;
import com.bluemoon.security.JwtTokenProvider;
import com.bluemoon.security.TokenBlacklistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = {
        BlueMoonApplicationTests.TestConfig.class,
        SecurityConfig.class,
        JwtTokenProvider.class,
        TokenBlacklistService.class,
        JwtAuthenticationFilter.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class BlueMoonApplicationTests {
    @org.springframework.test.context.bean.override.mockito.MockitoBean private com.bluemoon.user.repository.UserRepository userRepository;
    @org.springframework.test.context.bean.override.mockito.MockitoBean private com.bluemoon.user.repository.UserRoleRepository userRoleRepository;


    @Configuration
    @EnableAutoConfiguration
    @EnableConfigurationProperties(JwtProperties.class)
    static class TestConfig {
    }

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Test
    void contextLoadsCoreSecurityBeans() {
        assertThat(passwordEncoder).isNotNull();
        assertThat(jwtTokenProvider).isNotNull();
    }
}
