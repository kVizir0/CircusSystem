package com.example.demo.circus.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "numbers")
@Data
public class Number {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Название номера обязательно")
    @Size(min = 2, max = 200, message = "Название должно быть от 2 до 200 символов")
    @Column(nullable = false, length = 200)
    private String name;

    @Size(max = 500, message = "Описание не должно превышать 500 символов")
    @Column(length = 500)
    private String description;

    @ManyToMany
    @JoinTable(
            name = "number_staff",
            joinColumns = @JoinColumn(name = "number_id"),
            inverseJoinColumns = @JoinColumn(name = "staff_id")
    )
    private List<Staff> performers = new ArrayList<>();

    @ManyToMany(mappedBy = "numbers")
    private List<Performance> performances = new ArrayList<>();

    public String getPerformersNames() {
        if (performers == null || performers.isEmpty()) {
            return "Нет артистов";
        }
        return performers.stream()
                .map(staff -> staff.getLastName() + " " + staff.getFirstName().charAt(0) + ".")
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }

    public int getPerformersCount() {
        return performers != null ? performers.size() : 0;
    }
}