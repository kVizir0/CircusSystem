package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Публичные страницы
                        .requestMatchers("/", "/login", "/error").permitAll()
                        .requestMatchers("/css/**", "/js/**", "/images/**").permitAll()

                        // Dashboard доступен всем аутентифицированным
                        .requestMatchers("/dashboard").authenticated()

                        // Доступ только для ADMIN
                        .requestMatchers("/positions/**", "/admin/**").hasRole("ADMIN")

                        // Доступ только для MANAGER_PERSONNEL
                        .requestMatchers("/staff/**").hasRole("MANAGER_PERSONNEL")

                        // Доступ только для MANAGER_PLANNER
                        .requestMatchers("/numbers/**", "/performances/**").hasRole("MANAGER_PLANNER")

                        // Профиль доступен всем аутентифицированным пользователям
                        .requestMatchers("/profile/**").authenticated()

                        // Статистика доступна всем аутентифицированным пользователям
                        .requestMatchers("/statistics/**").authenticated()

                        // Информация об авторе доступна всем аутентифицированным пользователям
                        .requestMatchers("/about").authenticated()

                        // Все остальные запросы требуют аутентификации
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout=true")
                        .permitAll()
                )
                .exceptionHandling(exception -> exception
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            // Логируем попытку доступа
                            String username = request.getUserPrincipal() != null ?
                                    request.getUserPrincipal().getName() : "аноним";
                            System.out.println("Доступ запрещен для пользователя '" + username +
                                    "' на URL: " + request.getRequestURI());

                            response.sendRedirect("/custom-error/access-denied");
                        })
                        .authenticationEntryPoint((request, response, authException) -> {
                            // Обработка неавторизованных запросов
                            response.sendRedirect("/login");
                        })
                );

        return http.build();
    }
}