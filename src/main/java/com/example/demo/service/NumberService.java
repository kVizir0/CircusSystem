package com.example.demo.service;

import com.example.demo.circus.entity.Number;
import com.example.demo.circus.entity.Staff;
import com.example.demo.repository.NumberRepository;
import com.example.demo.repository.StaffRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class NumberService {

    @Autowired
    private NumberRepository numberRepository;

    @Autowired
    private StaffRepository staffRepository;

    public List<Number> getAllNumbers() {
        return numberRepository.findAllOrderedByName();
    }

    public List<Number> getAllNumbersWithPerformers() {
        return numberRepository.findAllWithPerformers();
    }

    public Optional<Number> getNumberById(Long id) {
        return numberRepository.findById(id);
    }

    public Optional<Number> getNumberWithPerformers(Long id) {
        Number number = numberRepository.findByIdWithPerformers(id);
        if (number != null && number.getPerformers() != null) {
            // Фильтруем null артистов
            number.setPerformers(
                    number.getPerformers().stream()
                            .filter(performer -> performer != null)
                            .collect(Collectors.toList())
            );
        }
        return Optional.ofNullable(number);
    }

    @Transactional
    public Number saveNumber(Number number) {
        return numberRepository.save(number);
    }

    @Transactional
    public Number saveNumberWithPerformers(Number number, List<Long> performerIds) {
        // Очищаем существующих артистов
        if (number.getPerformers() != null) {
            number.getPerformers().clear();
        }

        // Добавляем новых артистов
        if (performerIds != null) {
            for (Long performerId : performerIds) {
                Staff performer = staffRepository.findById(performerId)
                        .orElseThrow(() -> new RuntimeException("Артист не найден с ID: " + performerId));
                number.getPerformers().add(performer);
            }
        }

        return numberRepository.save(number);
    }

    @Transactional
    public void deleteNumber(Long id) {
        numberRepository.deleteById(id);
    }

    // В NumberService.java добавьте метод
    public List<Staff> getAvailablePerformers() {
        return staffRepository.findAll().stream()
                .filter(staff -> {
                    if (staff.getPosition() == null) return false;
                    String positionName = staff.getPosition().getName().toLowerCase();
                    // Исключаем административные должности
                    return !positionName.contains("администратор") &&
                            !positionName.contains("менеджер по подбору") &&
                            !positionName.contains("менеджер-планировщик") &&
                            !positionName.contains("менеджер по персоналу");
                })
                .sorted((s1, s2) -> {
                    int lastNameCompare = s1.getLastName().compareTo(s2.getLastName());
                    if (lastNameCompare != 0) return lastNameCompare;
                    return s1.getFirstName().compareTo(s2.getFirstName());
                })
                .collect(Collectors.toList());
    }

    public List<Number> searchNumbers(String query) {
        return numberRepository.findByNameContainingIgnoreCase(query);
    }
}