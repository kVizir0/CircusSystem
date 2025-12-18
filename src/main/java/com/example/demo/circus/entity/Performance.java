package com.example.demo.circus.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "performances")
@Data
public class Performance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Название представления обязательно")
    @Size(min = 2, max = 200, message = "Название должно быть от 2 до 200 символов")
    @Column(nullable = false, length = 200)
    private String name;

    @Size(max = 1000, message = "Описание не должно превышать 1000 символов")
    @Column(length = 1000)
    private String description;

    @ManyToMany
    @JoinTable(
            name = "performance_number",
            joinColumns = @JoinColumn(name = "performance_id"),
            inverseJoinColumns = @JoinColumn(name = "number_id")
    )
    @OrderColumn(name = "number_order") // Для сохранения порядка номеров
    private List<Number> numbers = new ArrayList<>();

    public String getNumbersList() {
        if (numbers == null || numbers.isEmpty()) {
            return "Нет номеров";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < numbers.size(); i++) {
            sb.append(i + 1).append(". ").append(numbers.get(i).getName());
            if (i < numbers.size() - 1) {
                sb.append("; ");
            }
        }
        return sb.toString();
    }

    public int getNumbersCount() {
        return numbers != null ? numbers.size() : 0;
    }

    public int getTotalPerformersCount() {
        if (numbers == null) return 0;
        return numbers.stream()
                .mapToInt(Number::getPerformersCount)
                .sum();
    }
}