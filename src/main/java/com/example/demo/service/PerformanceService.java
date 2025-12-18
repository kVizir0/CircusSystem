package com.example.demo.service;

import com.example.demo.circus.entity.Number;
import com.example.demo.circus.entity.Performance;
import com.example.demo.repository.NumberRepository;
import com.example.demo.repository.PerformanceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class PerformanceService {

    @Autowired
    private PerformanceRepository performanceRepository;

    @Autowired
    private NumberRepository numberRepository;

    public List<Performance> getAllPerformances() {
        return performanceRepository.findAllOrderedByName();
    }

    public List<Performance> getAllPerformancesWithNumbers() {
        return performanceRepository.findAllWithNumbers();
    }

    public Optional<Performance> getPerformanceById(Long id) {
        return performanceRepository.findById(id);
    }

    public Optional<Performance> getPerformanceWithNumbers(Long id) {
        Performance performance = performanceRepository.findByIdWithNumbers(id);

        if (performance != null) {
            System.out.println("Performance " + id + " loaded with " +
                    (performance.getNumbers() != null ? performance.getNumbers().size() : 0) + " numbers");

            if (performance.getNumbers() != null) {
                performance.getNumbers().forEach(n ->
                        System.out.println("  - Number: " + n.getId() + " - " + n.getName()));
            }
        }

        return Optional.ofNullable(performance);
    }

    @Transactional
    public Performance savePerformance(Performance performance) {
        return performanceRepository.save(performance);
    }

    @Transactional
    public Performance savePerformanceWithNumbers(Performance performance, List<Long> numberIds) {
        // Очищаем существующие номера
        if (performance.getNumbers() != null) {
            performance.getNumbers().clear();
        }

        // Добавляем новые номера в порядке следования из списка numberIds
        if (numberIds != null && !numberIds.isEmpty()) {
            for (Long numberId : numberIds) {
                Number number = numberRepository.findById(numberId)
                        .orElseThrow(() -> new RuntimeException("Номер не найден с ID: " + numberId));
                performance.getNumbers().add(number); // Порядок сохраняется в порядке добавления
            }
        }

        return performanceRepository.save(performance);
    }

    @Transactional
    public void deletePerformance(Long id) {
        performanceRepository.deleteById(id);
    }

    public List<Number> getAvailableNumbers() {
        return numberRepository.findAllOrderedByName();
    }

    public List<Performance> searchPerformances(String query) {
        return performanceRepository.findByNameContainingIgnoreCase(query);
    }

    // Статистика
    public long getTotalPerformancesCount() {
        return performanceRepository.count();
    }

    public long getTotalNumbersInPerformances() {
        return getAllPerformancesWithNumbers().stream()
                .mapToInt(Performance::getNumbersCount)
                .sum();
    }
}