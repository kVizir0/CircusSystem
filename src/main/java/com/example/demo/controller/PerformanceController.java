package com.example.demo.controller;

import com.example.demo.circus.entity.Number;
import com.example.demo.circus.entity.Performance;
import com.example.demo.service.PerformanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/performances")
public class PerformanceController {

    @Autowired
    private PerformanceService performanceService;

    // Список всех представлений
    @GetMapping
    public String getAllPerformances(Model model) {
        List<Performance> performances = performanceService.getAllPerformancesWithNumbers()
                .stream()
                .filter(p -> p.getNumbers() != null && !p.getNumbers().isEmpty())
                .collect(Collectors.toList());

        model.addAttribute("performances", performances);
        model.addAttribute("performance", new Performance());
        model.addAttribute("availableNumbers", performanceService.getAvailableNumbers());
        model.addAttribute("activePage", "performances");

        // Добавьте логирование
        System.out.println("=== GET /performances ===");
        System.out.println("Total numbers from service: " + performanceService.getAvailableNumbers().size());

        return "performances/list";
    }

    @PostMapping("/create")
    public String createPerformance(@ModelAttribute Performance performance,
                                    @RequestParam(value = "numberIds", required = false) List<Long> numberIds,
                                    RedirectAttributes redirectAttributes) {
        try {
            // Проверка на null
            if (numberIds == null || numberIds.isEmpty()) {
                throw new IllegalArgumentException("Необходимо выбрать хотя бы один номер");
            }

            // Проверяем, что номера существуют
            for (Long numberId : numberIds) {
                if (numberId == null) {
                    throw new IllegalArgumentException("Некорректный ID номера");
                }
            }

            // ИСПОЛЬЗУЕМ возвращаемое значение
            Performance savedPerformance = performanceService.savePerformanceWithNumbers(performance, numberIds);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Представление успешно создано (ID: " + savedPerformance.getId() + ")");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Ошибка при создании представления: " + e.getMessage());
        }
        return "redirect:/performances";
    }


    @GetMapping("/edit/{id}")
    public String editPerformanceForm(@PathVariable Long id, Model model) {
        System.out.println("=== EDIT PERFORMANCE FORM ===");
        System.out.println("Performance ID: " + id);

        Performance performance = performanceService.getPerformanceWithNumbers(id)
                .orElseThrow(() -> new RuntimeException("Представление не найдено"));

        System.out.println("Found performance: " + performance.getName());
        System.out.println("Numbers count: " + (performance.getNumbers() != null ? performance.getNumbers().size() : 0));

        if (performance.getNumbers() != null) {
            System.out.println("Numbers IDs in order:");
            performance.getNumbers().forEach(n -> System.out.println("  - " + n.getId() + ": " + n.getName()));
        }

        // Получаем доступные номера
        List<Number> availableNumbers = performanceService.getAvailableNumbers();
        System.out.println("Available numbers: " + availableNumbers.size());

        // Формируем строку с ID выбранных номеров в порядке их следования в представлении
        String selectedNumberIds = "";
        if (performance.getNumbers() != null && !performance.getNumbers().isEmpty()) {
            selectedNumberIds = performance.getNumbers().stream()
                    .map(n -> n.getId().toString())
                    .collect(Collectors.joining(","));
        }

        System.out.println("Selected Number IDs string: " + selectedNumberIds);

        model.addAttribute("performance", performance);
        model.addAttribute("availableNumbers", availableNumbers);
        model.addAttribute("selectedNumberIds", selectedNumberIds); // Передаем строку
        model.addAttribute("activePage", "performances");

        return "performances/edit";
    }

    @PostMapping("/update/{id}")
    public String updatePerformance(@PathVariable Long id,
                                    @ModelAttribute Performance updatedPerformance,
                                    @RequestParam(value = "numberIds", required = false) List<Long> numberIds,
                                    RedirectAttributes redirectAttributes) {
        try {
            Performance existingPerformance = performanceService.getPerformanceById(id)
                    .orElseThrow(() -> new RuntimeException("Представление не найдено"));

            // Обновляем основные поля
            existingPerformance.setName(updatedPerformance.getName());
            existingPerformance.setDescription(updatedPerformance.getDescription());

            // ИСПОЛЬЗУЕМ возвращаемое значение
            Performance savedPerformance = performanceService.savePerformanceWithNumbers(existingPerformance, numberIds);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Представление успешно обновлено (ID: " + savedPerformance.getId() + ")");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Ошибка при обновлении представления: " + e.getMessage());
            return "redirect:/performances/edit/" + id;
        }
        return "redirect:/performances";
    }

    @PostMapping("/delete/{id}")
    public String deletePerformance(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            performanceService.deletePerformance(id);
            redirectAttributes.addFlashAttribute("successMessage", "Представление успешно удалено");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при удалении представления: " + e.getMessage());
        }
        return "redirect:/performances";
    }

    @GetMapping("/search")
    public String searchPerformances(@RequestParam String query, Model model) {
        List<Performance> performances = performanceService.searchPerformances(query)
                .stream()
                .filter(p -> p.getNumbers() != null && !p.getNumbers().isEmpty())
                .collect(Collectors.toList());

        model.addAttribute("performances", performances);
        model.addAttribute("performance", new Performance());
        model.addAttribute("availableNumbers", performanceService.getAvailableNumbers());
        model.addAttribute("searchQuery", query);
        model.addAttribute("activePage", "performances");

        return "performances/list";
    }
}