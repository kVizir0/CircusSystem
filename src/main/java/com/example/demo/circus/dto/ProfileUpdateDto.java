package com.example.demo.circus.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProfileUpdateDto {

    // Логин - необязателен при смене пароля
    @Size(min = 3, max = 50, message = "Логин должен быть от 3 до 50 символов")
    private String username;

    // Для смены логина
    private String currentPasswordForLogin;

    // Для смены пароля - обязателен только при смене пароля
    private String currentPasswordForPassword;

    // Новый пароль - обязателен только при смене пароля
    @Size(min = 6, message = "Новый пароль должен быть не менее 6 символов")
    private String newPassword;

    // Подтверждение пароля
    private String confirmPassword;
}