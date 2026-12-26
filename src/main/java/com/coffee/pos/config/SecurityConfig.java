package com.coffee.pos.config;

import com.coffee.pos.dto.CommonResponse;
import com.coffee.pos.enums.CommonStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/** 以一組共用帳密（HTTP Basic）保護所有端點，只有 health 公開。 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ObjectMapper objectMapper,
            @Value("${pos.cors.allowed-origins}") List<String> allowedOrigins)
            throws Exception {
        AuthenticationEntryPoint unauthorized = unauthorizedEntryPoint(objectMapper);
        return http.authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers("/api/v1/health", "/api/v2/health")
                                        .permitAll()
                                        .anyRequest()
                                        .authenticated())
                .cors(cors -> cors.configurationSource(corsSource(allowedOrigins)))
                .httpBasic(basic -> basic.authenticationEntryPoint(unauthorized))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(unauthorized))
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 不使用 cookie session；寫入端點只收 JSON 或 PATCH，跨站請求會被 CORS preflight 擋下
                .csrf(AbstractHttpConfigurer::disable)
                .build();
    }

    /** 只允許清單內的前端網域跨站呼叫；清單為空時不送出任何 CORS 標頭。 */
    private static CorsConfigurationSource corsSource(List<String> allowedOrigins) {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        if (!allowedOrigins.isEmpty()) {
            CorsConfiguration config = new CorsConfiguration();
            config.setAllowedOrigins(allowedOrigins);
            config.setAllowedMethods(List.of("GET", "POST", "PATCH"));
            config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
            source.registerCorsConfiguration("/api/**", config);
        }
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(
            @Value("${pos.api.username}") String username,
            @Value("${pos.api.password}") String password,
            PasswordEncoder passwordEncoder) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new IllegalStateException(
                    "POS_API_USERNAME and POS_API_PASSWORD must not be blank");
        }
        return new InMemoryUserDetailsManager(
                User.withUsername(username).password(passwordEncoder.encode(password)).build());
    }

    private static AuthenticationEntryPoint unauthorizedEntryPoint(ObjectMapper objectMapper) {
        return (request, response, ex) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"coffee-pos\"");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(
                    response.getOutputStream(),
                    new CommonResponse("Unauthorized", CommonStatus.FAILED));
        };
    }
}
