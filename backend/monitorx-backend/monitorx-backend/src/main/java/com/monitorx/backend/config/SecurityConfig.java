package com.monitorx.backend.config;

import java.util.List;

import jakarta.servlet.DispatcherType;

import org.springframework.security.config.Customizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.http.HttpStatus;

@Configuration
public class SecurityConfig {
	@Value("${monitorx.cors.allowed-origin:http://localhost:5173}")
	private String allowedOrigin;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .csrf(AbstractHttpConfigurer::disable)
            .headers(headers -> headers
            	    .contentTypeOptions(Customizer.withDefaults())
            	    .frameOptions(frame -> frame.deny())
            	    .httpStrictTransportSecurity(hsts -> hsts
            	        .includeSubDomains(true)
            	        .maxAgeInSeconds(31536000)
            	    )
            	    .contentSecurityPolicy(csp -> csp
            	        .policyDirectives("default-src 'self'")
            	    )
            	)

            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                .requestMatchers(
                    "/",
                    "/error",
                    "/api/status",
                    "/api/auth/register",
                    "/api/auth/login"
                ).permitAll()

                .anyRequest().authenticated()
            )

            .oauth2ResourceServer(oauth2 -> oauth2

            	    .authenticationEntryPoint((request, response, exception) -> {
            	        response.setStatus(HttpStatus.UNAUTHORIZED.value());
            	        response.setContentType("application/json");

            	        response.getWriter().write(
            	            "{\"status\":401,"
            	            + "\"error\":\"Unauthorized\","
            	            + "\"message\":\"Authentication is required or token is invalid.\"}"
            	        );
            	    })

            	    .accessDeniedHandler((request, response, exception) -> {
            	        response.setStatus(HttpStatus.FORBIDDEN.value());
            	        response.setContentType("application/json");

            	        response.getWriter().write(
            	            "{\"status\":403,"
            	            + "\"error\":\"Forbidden\","
            	            + "\"message\":\"You do not have permission to access this resource.\"}"
            	        );
            	    })

            	    .jwt(jwt -> {})
            	);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
        	    List.of(allowedOrigin)
        	);

        configuration.setAllowedMethods(
            List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
        );

        configuration.setAllowedHeaders(
            List.of("Authorization", "Content-Type")
        );

        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }
}