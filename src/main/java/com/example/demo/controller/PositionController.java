package com.example.demo.controller;

import com.example.demo.circus.entity.Position;
import com.example.demo.service.PositionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/positions")
public class PositionController {

    @Autowired
    private PositionService positionService;

    // Главная страница со списком должностей
    @GetMapping
    public String getAllPositions(Model model) {
        List<Position> positions = positionService.getAllPositions();
        model.addAttribute("positions", positions);
        model.addAttribute("position", new Position()); // для формы добавления
        model.addAttribute("activePage", "positions"); // Добавьте это
        return "positions/list";
    }

    // Добавить новую должность
    @PostMapping("/add")
    public String addPosition(@Valid @ModelAttribute Position position,
                              BindingResult bindingResult,
                              Model model) {
        if (bindingResult.hasErrors()) {
            // Возвращаем на страницу с сообщением об ошибке
            model.addAttribute("positions", positionService.getAllPositions());
            return "positions/list"; // Возвращаем ту же страницу с ошибками
        }

        try {
            positionService.savePosition(position);
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Ошибка при сохранении: " + e.getMessage());
            model.addAttribute("positions", positionService.getAllPositions());
            return "positions/list";
        }

        return "redirect:/positions";
    }

    // Удалить должность
    @PostMapping("/delete/{id}")
    public String deletePosition(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            positionService.deletePosition(id);
            redirectAttributes.addFlashAttribute("successMessage", "Должность успешно удалена");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при удалении должности: " + e.getMessage());
        }
        return "redirect:/positions";
    }

    // 1. Форма редактирования (GET)
    @GetMapping("/edit/{id}")
    public String editPositionForm(@PathVariable Long id, Model model) {
        Position position = positionService.getPositionById(id)
                .orElseThrow(() -> new RuntimeException("Должность не найдена"));
        model.addAttribute("position", position);
        model.addAttribute("activePage", "positions"); // Добавьте это
        return "positions/edit"; // новый шаблон
    }

    // 2. Обработка обновления (POST)
    @PostMapping("/update/{id}")
    public String updatePosition(@PathVariable Long id,
                                 @Valid @ModelAttribute Position updatedPosition,
                                 BindingResult bindingResult,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("position", updatedPosition);
            return "positions/edit";
        }

        Position existingPosition = positionService.getPositionById(id)
                .orElseThrow(() -> new RuntimeException("Должность не найдена"));

        existingPosition.setName(updatedPosition.getName());
        existingPosition.setSalary(updatedPosition.getSalary());

        positionService.savePosition(existingPosition);

        return "redirect:/positions";
    }
}