package com.example.demo.controller;

import com.example.demo.circus.dto.UserCreateDto;
import com.example.demo.circus.entity.Staff;
import com.example.demo.circus.entity.User;
import com.example.demo.service.StaffService;
import com.example.demo.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private StaffService staffService;

    private static final List<String> ALLOWED_POSITIONS = List.of(
            "Администратор",
            "Менеджер по подбору персонала",
            "Менеджер-планировщик"
    );

    // Главная страница управления учетными записями
    @GetMapping
    public String manageUsers(Model model) {
        // Сотрудники без учетной записи
        List<Staff> eligibleStaff = userService.getEligibleStaffForAccount();

        // Все пользователи с данными о сотрудниках
        List<User> users = userService.getAllUsers();

        model.addAttribute("eligibleStaff", eligibleStaff);
        model.addAttribute("users", users);
        model.addAttribute("userDto", new UserCreateDto());
        model.addAttribute("activePage", "admin/users"); // Добавьте это
        return "admin/users/manage";
    }

    // Форма создания учетной записи
    @GetMapping("/create/{staffId}")
    public String createUserForm(@PathVariable Long staffId, Model model) {
        Staff staff = staffService.getStaffById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Сотрудник не найден"));

        // Проверяем, может ли сотрудник получить учетную запись
        if (!ALLOWED_POSITIONS.contains(staff.getPosition().getName())) {
            throw new IllegalArgumentException("Этому сотруднику нельзя создать учетную запись");
        }

        // Проверяем, что у сотрудника нет учетной записи
        if (staff.getUser() != null) {
            throw new IllegalArgumentException("У этого сотрудника уже есть учетная запись");
        }

        UserCreateDto userDto = new UserCreateDto();
        userDto.setStaffId(staffId);
        userDto.setRole(mapPositionToRole(staff.getPosition().getName()));

        model.addAttribute("staff", staff);
        model.addAttribute("userDto", userDto);
        model.addAttribute("positions", ALLOWED_POSITIONS);
        model.addAttribute("activePage", "admin/users"); // Добавьте это
        return "admin/users/create";
    }

    // Создание учетной записи
    @PostMapping("/create")
    public String createUser(@Valid @ModelAttribute UserCreateDto userDto,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            Staff staff = staffService.getStaffById(userDto.getStaffId())
                    .orElseThrow(() -> new IllegalArgumentException("Сотрудник не найден"));
            model.addAttribute("staff", staff);
            model.addAttribute("positions", ALLOWED_POSITIONS);
            return "admin/users/create";
        }

        try {
            userService.createUser(userDto);
            redirectAttributes.addFlashAttribute("successMessage", "Учетная запись успешно создана");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/admin/users/create/" + userDto.getStaffId();
        }

        return "redirect:/admin/users";
    }

    // Удаление учетной записи
    @PostMapping("/delete/{id}")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.deleteUser(id);
            redirectAttributes.addFlashAttribute("successMessage", "Учетная запись успешно удалена");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при удалении учетной записи");
        }

        return "redirect:/admin/users";
    }

    private String mapPositionToRole(String positionName) {
        return switch (positionName) {
            case "Администратор" -> "ADMIN";
            case "Менеджер по подбору персонала" -> "MANAGER_PERSONNEL";
            case "Менеджер-планировщик" -> "MANAGER_PLANNER";
            default -> throw new IllegalArgumentException("Неизвестная должность: " + positionName);
        };
    }
}