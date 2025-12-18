package com.example.demo.circus.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Entity
@Table(name = "staff")
@Data
public class Staff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Фамилия обязательна")
    @Column(name = "last_name", nullable = false, length = 200)
    private String lastName;

    @NotBlank(message = "Имя обязательно")
    @Column(name = "first_name", nullable = false, length = 200)
    private String firstName;

    @Column(name = "middle_name", length = 200)
    private String middleName;

    @ManyToOne
    @JoinColumn(name = "position_id", nullable = false)
    private Position position;

    @OneToOne(mappedBy = "staff", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    @JsonIgnore
    private User user;
}