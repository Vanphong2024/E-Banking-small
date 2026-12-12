package com.phong.mini_banking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Qualifier;
import jakarta.servlet.http.HttpServletResponse;
import com.phong.mini_banking.service.Adminservice;
import com.phong.mini_banking.service.CustomerUserDetailsService;
import com.phong.mini_banking.repository.Adminrepository;
import com.phong.mini_banking.entity.Role;
import com.phong.mini_banking.util.EmailNormalizer;

@Configuration
@EnableWebSecurity 
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    public AuthenticationProvider adminAuthenticationProvider(
            Adminservice adminService,
            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(adminService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationProvider customerAuthenticationProvider(
            CustomerUserDetailsService customerService,
            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customerService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }
    
    @Bean 
    @Order(1)
    public SecurityFilterChain adminSecurityFilterChain(
            HttpSecurity http,
            @Qualifier("adminAuthenticationProvider")
            AuthenticationProvider adminAuthenticationProvider,
            Adminrepository adminRepository,
            SessionRegistry sessionRegistry)
    throws Exception{
        http
        .securityMatcher("/admin/**", "/staff/**", "/user/**", "/bank-account/**")
        .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/admin/login").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/staff/accounts/**").access(AuthorizationManagers.allOf(
                    AuthorityAuthorizationManager.hasRole("STAFF"),
                    AuthorityAuthorizationManager.hasAuthority("STAFF_CUSTOMER_ACCOUNT")))
                .requestMatchers("/staff/create", "/bank-account/open-account/**", "/bank-account/create")
                    .access(AuthorizationManagers.allOf(
                        AuthorityAuthorizationManager.hasRole("STAFF"),
                        AuthorityAuthorizationManager.hasAuthority("STAFF_CUSTOMER_ACCOUNT")))
                .requestMatchers("/staff/**", "/user/**", "/bank-account/**")
                    .hasRole("STAFF")
                .anyRequest().authenticated()
        )
        .formLogin(form -> form
              .loginPage("/admin/login")
                .loginProcessingUrl("/admin/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> {
                    boolean isAdmin = authentication.getAuthorities().stream()
                            .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
                    response.sendRedirect(request.getContextPath()
                            + (isAdmin ? "/admin/dashboard" : "/staff"));
                })
                .failureHandler((request, response, exception) -> {
                    String email = request.getParameter("email");
                    boolean lockedStaff = email != null && !email.isBlank()
                            && adminRepository.findByNormalizedEmail(EmailNormalizer.normalize(email))
                                    .filter(admin -> admin.getRole() == Role.STAFF)
                                    .map(admin -> "LOCKED".equals(admin.getStatus()))
                                    .orElse(false);
                    String reason = lockedStaff ? "?accountLocked" : "?error";
                    response.sendRedirect(request.getContextPath() + "/admin/login" + reason);
                })
                .permitAll()
        )
        .authenticationProvider(adminAuthenticationProvider)
        .sessionManagement(session -> session
                .maximumSessions(-1)
                .sessionRegistry(sessionRegistry))
        .exceptionHandling(exceptions -> exceptions.accessDeniedHandler(
                (request, response, exception) -> {
                    if (exception instanceof InvalidCsrfTokenException
                    && request.getRequestURI().startsWith(
                            request.getContextPath() + "/admin/staff")) {
                if (request.getSession(false) != null) {
                    request.getSession(false).invalidate();
                }
                SecurityContextHolder.clearContext();
                response.sendRedirect(request.getContextPath()
                        + "/admin/login?sessionExpired");
                return;
            }
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
        }))
                .logout(logout -> logout
                .logoutUrl("/admin/logout")
                .logoutSuccessUrl("/admin/login?logout")
            );

        return http.build();
        }
@Bean 
@Order(2)
public SecurityFilterChain customerSecurity(
        HttpSecurity http,
        @Qualifier("customerAuthenticationProvider")
    AuthenticationProvider customerAuthenticationProvider)
        throws Exception {

    http
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/customer/login", "/login", "/customer-login", "/error",
                "/", "/css/**", "/js/**", "/images/**",
                "/customer/session-status").permitAll()
        .requestMatchers("/ebanking", "/transactions/**", "/customer/profile").hasRole("CUSTOMER")
        .anyRequest().authenticated()
    )
    .formLogin(form -> form
        .loginPage("/customer/login")
        .loginProcessingUrl("/customer/login")
        .usernameParameter("email")
        .passwordParameter("password")
        .defaultSuccessUrl("/ebanking", true)
        .failureUrl("/customer/login?error")
        .permitAll()
    )
    .logout(logout -> logout
        .logoutUrl("/customer/logout")
        .logoutSuccessUrl("/customer/login?logout")
        .invalidateHttpSession(true)
        .clearAuthentication(true)
        .permitAll()
    )
    .authenticationProvider(customerAuthenticationProvider)
    .sessionManagement(session -> session
        .maximumSessions(1)
        .maxSessionsPreventsLogin(false)
        .expiredUrl("/customer/login?sessionReplaced"))
    .exceptionHandling(exceptions -> exceptions.accessDeniedHandler(
        (request, response, exception) -> {
            String path = request.getServletPath();
                if (exception instanceof CsrfException
                        && "POST".equals(request.getMethod())
                        && ("/customer/login".equals(path)
                            || "/login".equals(path)
                            || "/customer-login".equals(path))) {
                    response.sendRedirect(request.getContextPath()
                            + "/customer/login?sessionExpired");
                    return;
                }
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
            })
        );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }
}
