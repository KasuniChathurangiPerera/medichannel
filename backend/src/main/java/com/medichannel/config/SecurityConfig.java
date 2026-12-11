package com.medichannel.config;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import com.medichannel.auth.service.JwtAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final ZoneId COLOMBO_ZONE = ZoneId.of("Asia/Colombo");

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(
                                    "{\"timestamp\":\"" + OffsetDateTime.now(COLOMBO_ZONE) +
                                            "\",\"status\":401,\"error\":\"Unauthorized\"," +
                                            "\"message\":\"Authentication is required.\"}"
                            );
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.getWriter().write(
                                    "{\"timestamp\":\"" + OffsetDateTime.now(COLOMBO_ZONE) +
                                            "\",\"status\":403,\"error\":\"Forbidden\"," +
                                            "\"message\":\"You do not have permission to access this resource.\"}"
                            );
                        })
                )

                .authorizeHttpRequests(auth -> auth
                        // Guest / Public routes
                        .requestMatchers("/api/health", "/actuator/health")
                        .permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/logout")
                        .permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/public/**")
                        .permitAll()

                        // STOMP handshake endpoint; authentication and destination authorization
                        // are enforced per STOMP frame in WebSocketSecurityInterceptor.
                        .requestMatchers("/ws/**")
                        .permitAll()

                        // Role-restricted API namespaces (enforced in addition to @PreAuthorize)
                        .requestMatchers("/api/appointments/**", "/api/customer/**")
                        .hasRole("CUSTOMER")

                        .requestMatchers("/api/doctor/**")
                        .hasRole("DOCTOR")

                        .requestMatchers("/api/manager/**")
                        .hasRole("MANAGER")

                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")

                        // Medical/consultation data is never visible to ADMIN or MANAGER
                        .requestMatchers("/api/consultations/**")
                        .hasAnyRole("CUSTOMER", "DOCTOR")

                        .anyRequest()
                        .authenticated()
                )

                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.frontend-origin}") String origin) {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(List.of(origin));

        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));

        configuration.setAllowedHeaders(List.of(
                "Content-Type",
                "Authorization",
                "X-CSRF-TOKEN"
        ));

        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }
}
