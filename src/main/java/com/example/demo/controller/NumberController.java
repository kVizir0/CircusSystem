package com.example.demo.controller;

import com.example.demo.circus.entity.Number;
import com.example.demo.circus.entity.Staff;
import com.example.demo.service.NumberService;
import com.example.demo.service.StaffService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/numbers")
public class NumberController {

    @Autowired
    private NumberService numberService;

    @Autowired
    private StaffService staffService;

    // Список всех номеров и форма создания
    @GetMapping
    public String getAllNumbers(Model model) {
        // Номера для таблицы - фильтруем только те, где есть артисты
        List<Number> numbers = numberService.getAllNumbers().stream()
                .filter(n -> n.getPerformers() != null && !n.getPerformers().isEmpty())
                .collect(Collectors.toList());

        model.addAttribute("numbers", numbers);
        model.addAttribute("number", new Number());

        // Получаем список доступных артистов (исключаем административные должности)
        List<Staff> availablePerformers = staffService.getAllStaff().stream()
                .filter(staff -> {
                    if (staff.getPosition() == null) return false;
                    String positionName = staff.getPosition().getName().toLowerCase();
                    return !positionName.contains("администратор") &&
                            !positionName.contains("менеджер");
                })
                .sorted((s1, s2) -> {
                    int lastNameCompare = s1.getLastName().compareTo(s2.getLastName());
                    if (lastNameCompare != 0) return lastNameCompare;
                    return s1.getFirstName().compareTo(s2.getFirstName());
                })
                .collect(Collectors.toList());

        model.addAttribute("availablePerformers", availablePerformers);
        model.addAttribute("activePage", "numbers");

        System.out.println("Total staff from service: " + staffService.getAllStaff().size());
        System.out.println("Available performers after filtering: " + availablePerformers.size());

        // Вывод информации о каждом сотруднике
        staffService.getAllStaff().forEach(staff -> {
            System.out.println("Staff: " + staff.getLastName() + " " + staff.getFirstName() +
                    " | Position: " + (staff.getPosition() != null ? staff.getPosition().getName() : "null"));
        });

        return "numbers/list";
    }

    @PostMapping("/create")
    public String createNumber(@ModelAttribute Number number,
                               @RequestParam(value = "performerIds", required = false) String performerIdsStr,
                               RedirectAttributes redirectAttributes) {
        try {
            // Преобразуем строку ID в List<Long>
            List<Long> performerIds = new ArrayList<>();
            if (performerIdsStr != null && !performerIdsStr.isEmpty()) {
                String[] idsArray = performerIdsStr.split(",");
                for (String idStr : idsArray) {
                    if (!idStr.trim().isEmpty()) {
                        performerIds.add(Long.parseLong(idStr.trim()));
                    }
                }
            }

            if (performerIds.isEmpty()) {
                throw new IllegalArgumentException("Необходимо добавить хотя бы одного артиста");
            }

            numberService.saveNumberWithPerformers(number, performerIds);
            redirectAttributes.addFlashAttribute("successMessage", "Номер успешно создан");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при создании номера: " + e.getMessage());
        }

        return "redirect:/numbers";
    }

    @GetMapping("/edit/{id}")
    public String editNumberForm(@PathVariable Long id, Model model) {
        System.out.println("=== EDIT NUMBER FORM ===");
        System.out.println("Number ID: " + id);

        Number number = numberService.getNumberWithPerformers(id)
                .orElseThrow(() -> new RuntimeException("Номер не найден"));

        System.out.println("Found number: " + number.getName());
        System.out.println("Performers count: " + (number.getPerformers() != null ? number.getPerformers().size() : 0));

        if (number.getPerformers() != null) {
            System.out.println("Performers IDs:");
            number.getPerformers().forEach(p -> System.out.println("  - " + p.getId() + ": " + p.getLastName() + " " + p.getFirstName()));
        }

        // Получаем доступных артистов
        List<Staff> availablePerformers = numberService.getAvailablePerformers();
        System.out.println("Available performers: " + availablePerformers.size());

        // Формируем строку с ID выбранных артистов
        String performerIds = "";
        if (number.getPerformers() != null && !number.getPerformers().isEmpty()) {
            performerIds = number.getPerformers().stream()
                    .map(p -> p.getId().toString())
                    .collect(Collectors.joining(","));
        }

        System.out.println("Performer IDs string: " + performerIds);

        model.addAttribute("number", number);
        model.addAttribute("availablePerformers", availablePerformers);
        model.addAttribute("performerIds", performerIds);
        model.addAttribute("activePage", "numbers");

        return "numbers/edit";
    }

    // Обновление номера
    @PostMapping("/update/{id}")
    public String updateNumber(@PathVariable Long id,
                               @ModelAttribute Number updatedNumber,
                               @RequestParam(value = "performerIds", required = false) String performerIdsStr,
                               RedirectAttributes redirectAttributes) {
        try {
            // Преобразуем строку ID в List<Long>
            List<Long> performerIds = new ArrayList<>();
            if (performerIdsStr != null && !performerIdsStr.isEmpty()) {
                String[] idsArray = performerIdsStr.split(",");
                for (String idStr : idsArray) {
                    if (!idStr.trim().isEmpty()) {
                        performerIds.add(Long.parseLong(idStr.trim()));
                    }
                }
            }

            // Проверяем, что есть хотя бы один артист
            if (performerIds.isEmpty()) {
                throw new IllegalArgumentException("Необходимо выбрать хотя бы одного артиста");
            }

            // Получаем существующий номер
            Number existingNumber = numberService.getNumberById(id)
                    .orElseThrow(() -> new RuntimeException("Номер не найден"));

            // Обновляем основные поля
            existingNumber.setName(updatedNumber.getName());
            existingNumber.setDescription(updatedNumber.getDescription());

            // Обновляем артистов
            numberService.saveNumberWithPerformers(existingNumber, performerIds);
            redirectAttributes.addFlashAttribute("successMessage", "Номер успешно обновлен");

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при обновлении номера: " + e.getMessage());
            return "redirect:/numbers/edit/" + id;
        }
        return "redirect:/numbers";
    }

    // Удаление номера
    @PostMapping("/delete/{id}")
    public String deleteNumber(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            numberService.deleteNumber(id);
            redirectAttributes.addFlashAttribute("successMessage", "Номер успешно удален");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при удалении номера: " + e.getMessage());
        }
        return "redirect:/numbers";
    }

    @GetMapping("/search")
    public String searchNumbers(@RequestParam String query, Model model) {
        model.addAttribute("numbers", numberService.searchNumbers(query));
        model.addAttribute("searchQuery", query);

        // Также добавляем данные для формы
        model.addAttribute("number", new Number());
        model.addAttribute("availablePerformers", numberService.getAvailablePerformers());
        model.addAttribute("performerCount", 1);
        model.addAttribute("availableCounts", List.of(1, 2, 3, 4, 5));

        // Атрибут для активной страницы навигации
        model.addAttribute("activePage", "numbers");

        return "numbers/list";
    }
}