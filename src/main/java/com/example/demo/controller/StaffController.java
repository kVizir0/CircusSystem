package com.example.demo.controller;

import com.example.demo.circus.entity.Position;
import com.example.demo.circus.entity.Staff;
import com.example.demo.circus.entity.User;
import com.example.demo.service.PositionService;
import com.example.demo.service.UserService;
import com.example.demo.service.StaffService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/staff")
public class StaffController {

    @Autowired
    private StaffService staffService;

    @Autowired
    private UserService userService;

    @Autowired
    private PositionService positionService;

    // Список всех сотрудников
    @GetMapping
    public String getAllStaff(Model model) {
        List<Staff> staffList = staffService.getAllStaff();
        List<Position> positions = positionService.getAllPositions();

        // Вычисляем количество артистов
        long artistsCount = staffList.stream()
                .filter(staff -> staff.getPosition() != null)
                .filter(staff -> {
                    String positionName = staff.getPosition().getName().toLowerCase();
                    return !positionName.contains("администратор") &&
                            !positionName.contains("менеджер");
                })
                .count();

        model.addAttribute("staffList", staffList);
        model.addAttribute("positions", positions);
        model.addAttribute("staff", new Staff());
        model.addAttribute("activePage", "staff");
        model.addAttribute("artistsCount", artistsCount); // Добавляем статистику

        return "staff/list";
    }

    // Добавить сотрудника
    @PostMapping("/add")
    public String addStaff(@ModelAttribute Staff staff,
                           @RequestParam Long positionId) {
        Position position = positionService.getPositionById(positionId)
                .orElseThrow(() -> new RuntimeException("Должность не найдена"));
        staff.setPosition(position);
        staffService.saveStaff(staff);
        return "redirect:/staff";
    }

    // Форма редактирования
    @GetMapping("/edit/{id}")
    public String editStaffForm(@PathVariable Long id, Model model) {
        Staff staff = staffService.getStaffById(id)
                .orElseThrow(() -> new RuntimeException("Сотрудник не найден"));
        model.addAttribute("staff", staff);
        model.addAttribute("positions", positionService.getAllPositions());
        model.addAttribute("activePage", "staff"); // Добавьте это
        return "staff/edit";
    }

    // Обновить сотрудника
    @PostMapping("/update/{id}")
    public String updateStaff(@PathVariable Long id,
                              @ModelAttribute Staff updatedStaff,
                              @RequestParam Long positionId,
                              RedirectAttributes redirectAttributes) {
        try {
            Staff existingStaff = staffService.getStaffById(id)
                    .orElseThrow(() -> new RuntimeException("Сотрудник не найден"));
            Position oldPosition = existingStaff.getPosition();
            Position newPosition = positionService.getPositionById(positionId)
                    .orElseThrow(() -> new RuntimeException("Должность не найдена"));

            boolean wasAdminPosition = isAdminPosition(oldPosition);
            boolean isAdminPositionNow = isAdminPosition(newPosition);
            boolean hasAccount = existingStaff.getUser() != null;

            // СЦЕНАРИЙ 3: Админ → Артист (удаляем учетку)
            if (wasAdminPosition && !isAdminPositionNow && hasAccount) {
                // Важно: сначала разорвать связь, потом удалить пользователя
                User user = existingStaff.getUser();

                // Разрываем связь со стороны Staff
                existingStaff.setUser(null);

                // Сохраняем Staff без связи с User
                staffService.saveStaff(existingStaff);

                // Теперь удаляем User
                userService.deleteUser(user.getId());

                redirectAttributes.addFlashAttribute("warningMessage",
                        "Учетная запись удалена. Сотрудник больше не имеет доступа к системе");
            }
            // СЦЕНАРИЙ 1: Админ → Другой админ (обновляем роль)
            else if (wasAdminPosition && isAdminPositionNow && hasAccount) {
                User user = existingStaff.getUser();
                String newRole = mapPositionToRole(newPosition.getName());
                user.setRole(newRole);
                userService.saveUser(user);

                redirectAttributes.addFlashAttribute("infoMessage",
                        "Роль пользователя обновлена на '" + newRole + "'");
            }
            // СЦЕНАРИЙ 4: Артист → Админ (информируем)
            else if (!wasAdminPosition && isAdminPositionNow) {
                redirectAttributes.addFlashAttribute("infoMessage",
                        "Сотрудник назначен на административную должность. " +
                                "Создайте учетную запись в разделе 'Учетные записи'");
            }

            // Обновляем основные данные сотрудника (кроме связи с User)
            existingStaff.setLastName(updatedStaff.getLastName());
            existingStaff.setFirstName(updatedStaff.getFirstName());
            existingStaff.setMiddleName(updatedStaff.getMiddleName());
            existingStaff.setPosition(newPosition);

            // Сохраняем обновленного сотрудника
            staffService.saveStaff(existingStaff);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Данные сотрудника обновлены");

        } catch (Exception e) {
            e.printStackTrace(); // Для отладки
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Ошибка при обновлении: " + e.getMessage());
            return "redirect:/staff/edit/" + id;
        }

        return "redirect:/staff";
    }

    // Метод для маппинга должности в роль
    private String mapPositionToRole(String positionName) {
        if (positionName.contains("Администратор")) {
            return "ADMIN";
        } else if (positionName.contains("Менеджер по подбору персонала")) {
            return "MANAGER_PERSONNEL";
        } else if (positionName.contains("Менеджер-планировщик")) {
            return "MANAGER_PLANNER";
        } else if (positionName.contains("Менеджер по персоналу")) {
            return "MANAGER_PERSONNEL";
        }
        return "USER"; // или null, если не админская должность
    }

    // Вспомогательный метод для проверки административной должности
    private boolean isAdminPosition(Position position) {
        if (position == null || position.getName() == null) return false;

        String positionName = position.getName().toLowerCase();
        return positionName.contains("администратор") ||
                positionName.contains("менеджер по подбору") ||
                positionName.contains("менеджер-планировщик") ||
                positionName.contains("менеджер по персоналу");
    }

    // Удалить сотрудника
    @PostMapping("/delete/{id}")
    public String deleteStaff(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            staffService.deleteStaff(id);
            redirectAttributes.addFlashAttribute("successMessage", "Сотрудник успешно удален");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Ошибка при удалении сотрудника: " + e.getMessage());
        }
        return "redirect:/staff";
    }
}