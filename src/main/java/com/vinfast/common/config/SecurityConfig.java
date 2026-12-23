package com.vinfast.common.config;

import com.vinfast.domain.user.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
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

import java.util.List;

/**
 * Pure REST API Spring Security Configuration with CORS, JWT Filter, and RBAC support.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(CustomUserDetailsService userDetailsService, JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @org.springframework.beans.factory.annotation.Value("${app.cors.allowed-origins:${FRONTEND_URL:http://localhost:3000},http://127.0.0.1:3000}")
    private String allowedOriginsConfig;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = java.util.Arrays.stream(allowedOriginsConfig.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        configuration.setAllowedOriginPatterns(origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With", "Accept", "Origin"));
        configuration.setExposedHeaders(List.of("Authorization", "Content-Disposition"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider())
                .authorizeHttpRequests(auth -> auth
                        // Public Endpoints
                        .requestMatchers("/api/v1/auth/me", "/api/v1/auth/me/password").authenticated()
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/api/v1/portal/**").permitAll()
                        .requestMatchers("/api/v1/payments/config", "/api/v1/payments/preorder-checkout", "/api/v1/payments/vnpay/ipn", "/api/v1/payments/momo/ipn", "/api/v1/payments/stripe/webhook", "/api/v1/payments/sandbox/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/vehicles/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/tracking/charging-stations").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/preorders").permitAll()
                        .requestMatchers("/ws/**", "/ws/raw/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        // Specific RBAC prefix routes (read-only cross-role rules precede prefix guards)
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/evm/allocations/**", "/api/v1/evm/parts/**").hasAnyRole("EVM_STAFF", "SC_STAFF", "ADMIN", "SUPER_ADMIN", "FLEET_MANAGER")
                        .requestMatchers("/api/v1/evm/**").hasAnyRole("EVM_STAFF", "ADMIN", "SUPER_ADMIN", "FLEET_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/sc/claims/**").hasAnyRole("SC_STAFF", "SC_TECHNICIAN", "EVM_STAFF", "ADMIN", "SUPER_ADMIN", "FLEET_MANAGER", "DISPATCHER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/sc/claims/*/complete").hasAnyRole("SC_STAFF", "SC_TECHNICIAN", "ADMIN", "SUPER_ADMIN", "FLEET_MANAGER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/sc/inventory/**").hasAnyRole("SC_STAFF", "EVM_STAFF", "ADMIN", "SUPER_ADMIN", "FLEET_MANAGER", "DISPATCHER")
                        .requestMatchers("/api/v1/sc/**").hasAnyRole("SC_STAFF", "ADMIN", "SUPER_ADMIN", "FLEET_MANAGER", "DISPATCHER")
                        .requestMatchers("/api/v1/sctech/**").hasAnyRole("SC_TECHNICIAN", "ADMIN", "DRIVER")
                        // General authenticated APIs
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"success\":false,\"errorCode\":\"UNAUTHORIZED\",\"message\":\"" + authException.getMessage() + "\"}");
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"success\":false,\"errorCode\":\"FORBIDDEN\",\"message\":\"" + accessDeniedException.getMessage() + "\"}");
                        }))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
