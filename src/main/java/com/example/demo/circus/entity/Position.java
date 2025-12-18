package com.example.demo.circus.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.math.BigDecimal;

@Entity
@Table(name = "positions")
@Data
public class Position {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Название должности обязательно")
    @Column(nullable = false, length = 200)
    private String name;

    @Min(value = 0, message = "Зарплата не может быть отрицательной")
    @Column(name = "salary", precision = 10, scale = 2)
    private BigDecimal salary;
}