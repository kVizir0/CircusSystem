package com.example.demo.controller;

import com.example.demo.circus.entity.Position;
import com.example.demo.circus.entity.Staff;
import com.example.demo.circus.entity.User;
import com.example.demo.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class StatisticsController {

    @Autowired
    private PositionService positionService;

    @Autowired
    private StaffService staffService;

    @Autowired
    private UserService userService;

    @Autowired
    private NumberService numberService;

    @Autowired
    private PerformanceService performanceService;

    @GetMapping("/statistics")
    public String statistics(Model model) {
        System.out.println("=== StatisticsController вызван ===");

        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();

            // Определяем роли
            boolean isAdmin = false;
            boolean isManagerPersonnel = false;
            boolean isManagerPlanner = false;

            if (auth != null && auth.getAuthorities() != null) {
                isAdmin = auth.getAuthorities().stream()
                        .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_ADMIN"));
                isManagerPersonnel = auth.getAuthorities().stream()
                        .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_MANAGER_PERSONNEL"));
                isManagerPlanner = auth.getAuthorities().stream()
                        .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_MANAGER_PLANNER"));
            }

            // ВСЕГДА передаем роли в модель
            model.addAttribute("isAdmin", isAdmin);
            model.addAttribute("isManagerPersonnel", isManagerPersonnel);
            model.addAttribute("isManagerPlanner", isManagerPlanner);
            model.addAttribute("username", auth != null ? auth.getName() : "Гость");
            model.addAttribute("activePage", "statistics");

            // Подготавливаем данные
            Map<String, Object> stats = new LinkedHashMap<>();

            // БАЗОВЫЕ ДАННЫЕ (для всех)
            int totalStaff = staffService.getAllStaff().size();
            int usersCount = userService.getAllUsers().size();
            int performancesCount = performanceService.getAllPerformances().size();

            stats.put("totalStaff", totalStaff);
            stats.put("users", usersCount);
            stats.put("numbers", numberService.getAllNumbers().size());
            stats.put("performances", performancesCount);

            // 1. ДАННЫЕ ДЛЯ АДМИНИСТРАТОРА
            if (isAdmin) {
                // Административные должности
                List<String> adminPositions = List.of("Администратор", "Менеджер по подбору персонала", "Менеджер-планировщик");

                // Все сотрудники на административных должностях
                List<Staff> adminStaff = staffService.getAllStaff().stream()
                        .filter(staff -> staff.getPosition() != null &&
                                adminPositions.contains(staff.getPosition().getName()))
                        .collect(Collectors.toList());

                // Все пользователи в системе
                List<User> allUsers = userService.getAllUsers();

                // Создаем мапу Staff ID -> User для быстрого поиска
                Map<Long, User> staffIdToUser = allUsers.stream()
                        .filter(u -> u.getStaff() != null)
                        .collect(Collectors.toMap(u -> u.getStaff().getId(), u -> u));

                // ПОДСЧЕТ ДЛЯ АДМИНИСТРАТИВНЫХ ДОЛЖНОСТЕЙ:
                // 1. С аккаунтами (из всех пользователей, у которых сотрудник на админ должности)
                long adminWithAccounts = allUsers.stream()
                        .filter(user -> user.getStaff() != null)
                        .filter(user -> {
                            Staff staff = user.getStaff();
                            return staff.getPosition() != null &&
                                    adminPositions.contains(staff.getPosition().getName());
                        })
                        .count();

                // 2. Без аккаунтов (все админ сотрудники минус те, у кого есть аккаунт)
                long adminWithoutAccounts = 0;
                for (Staff staff : adminStaff) {
                    if (!staffIdToUser.containsKey(staff.getId())) {
                        adminWithoutAccounts++;
                    }
                }

                // 3. Всего пользователей в системе (ВСЕХ типов)
                long totalUsers = allUsers.size();

                // Для отладки - выводим подробную информацию
                System.out.println("=== ОТЛАДКА АДМИН СТАТИСТИКИ ===");
                System.out.println("Административные должности: " + adminPositions);
                System.out.println("Всего сотрудников на админ должностях: " + adminStaff.size());

                System.out.println("\nАдмин сотрудники:");
                adminStaff.forEach(staff -> {
                    boolean hasAccount = staffIdToUser.containsKey(staff.getId());
                    System.out.println("  - " + staff.getLastName() + " " + staff.getFirstName() +
                            " (" + staff.getPosition().getName() + ")" +
                            " - аккаунт: " + (hasAccount ? "ДА" : "НЕТ"));
                });

                System.out.println("\nВсе пользователи в системе (" + allUsers.size() + "):");
                allUsers.forEach(user -> {
                    String staffName = user.getStaff() != null ?
                            user.getStaff().getLastName() + " " + user.getStaff().getFirstName() : "НЕТ СОТРУДНИКА";
                    String position = user.getStaff() != null && user.getStaff().getPosition() != null ?
                            user.getStaff().getPosition().getName() : "БЕЗ ДОЛЖНОСТИ";
                    System.out.println("  - " + user.getUsername() + " -> " + staffName + " (" + position + ")");
                });

                System.out.println("\nИТОГО:");
                System.out.println("Админ сотрудников с аккаунтами: " + adminWithAccounts);
                System.out.println("Админ сотрудников без аккаунтов: " + adminWithoutAccounts);
                System.out.println("Всего пользователей в системе: " + totalUsers);

                // Сохраняем данные
                stats.put("adminStaffCount", adminStaff.size());
                stats.put("adminWithAccounts", adminWithAccounts);  // Только админы с аккаунтами
                stats.put("adminWithoutAccounts", adminWithoutAccounts); // Админы без аккаунтов
                stats.put("usersWithAccounts", totalUsers); // Все пользователи (3)
                stats.put("adminEligible", adminWithoutAccounts); // "Могут получить доступ" = админы без аккаунтов

                stats.put("positions", positionService.getAllPositions().size());

                BigDecimal maxSalary = positionService.getAllPositions().stream()
                        .map(p -> p.getSalary() != null ? p.getSalary() : BigDecimal.ZERO)
                        .max(BigDecimal::compareTo)
                        .orElse(BigDecimal.ZERO);
                stats.put("maxSalary", maxSalary);

                // Распределение артисты/администрация
                List<Staff> allStaff = staffService.getAllStaff();
                long performersCount = allStaff.stream()
                        .filter(staff -> {
                            if (staff.getPosition() == null) return false;
                            String position = staff.getPosition().getName().toLowerCase();
                            return !position.contains("администратор") &&
                                    !position.contains("менеджер по подбору") &&
                                    !position.contains("менеджер-планировщик");
                        })
                        .count();
                long adminCount = allStaff.size() - performersCount;
                stats.put("adminPerformersCount", performersCount);
                stats.put("adminAdminCount", adminCount);
            }

            // 2. ДАННЫЕ ДЛЯ МЕНЕДЖЕРА ПО ПЕРСОНАЛУ
            if (isManagerPersonnel) {
                // Распределение по должностям (сколько человек на каждой должности)
                Map<String, Long> positionsDistribution = staffService.getAllStaff().stream()
                        .filter(staff -> staff.getPosition() != null)
                        .collect(Collectors.groupingBy(
                                staff -> staff.getPosition().getName(),
                                Collectors.counting()
                        ));

                // Преобразуем в список для передачи в шаблон
                List<Map<String, Object>> positionsData = new ArrayList<>();
                positionsDistribution.forEach((positionName, count) -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("name", positionName);
                    data.put("count", count);

                    // Находим зарплату для этой должности
                    BigDecimal salary = positionService.getAllPositions().stream()
                            .filter(p -> p.getName().equals(positionName))
                            .findFirst()
                            .map(Position::getSalary)
                            .orElse(BigDecimal.ZERO);
                    data.put("salary", salary);

                    positionsData.add(data);
                });

                // Сортируем по количеству сотрудников (по убыванию)
                positionsData.sort((a, b) -> Long.compare(
                        (Long) b.get("count"),
                        (Long) a.get("count")
                ));

                // Берем топ-5 должностей
                List<Map<String, Object>> topPositions = positionsData.stream()
                        .limit(5)
                        .collect(Collectors.toList());

                // Зарплаты
                List<BigDecimal> salaries = positionService.getAllPositions().stream()
                        .map(p -> p.getSalary() != null ? p.getSalary() : BigDecimal.ZERO)
                        .collect(Collectors.toList());

                BigDecimal avgSalary = BigDecimal.ZERO;
                BigDecimal maxSalary = BigDecimal.ZERO;
                BigDecimal minSalary = BigDecimal.ZERO;

                if (!salaries.isEmpty()) {
                    BigDecimal sum = salaries.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                    avgSalary = sum.divide(BigDecimal.valueOf(salaries.size()), 2, RoundingMode.HALF_UP);
                    maxSalary = salaries.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    minSalary = salaries.stream().min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                }

                stats.put("positionsDistribution", positionsDistribution);
                stats.put("topPositions", topPositions);
                stats.put("positionsCount", positionsDistribution.size());
                stats.put("avgSalary", avgSalary);
                stats.put("maxSalary", maxSalary);
                stats.put("minSalary", minSalary);

                // Количество артистов (не административные должности)
                long performersCount = staffService.getAllStaff().stream()
                        .filter(staff -> {
                            if (staff.getPosition() == null) return false;
                            String position = staff.getPosition().getName().toLowerCase();
                            return !position.contains("администратор") &&
                                    !position.contains("менеджер") &&
                                    !position.contains("планировщик");
                        })
                        .count();
                stats.put("performersCount", performersCount);
            }

            // 3. ДАННЫЕ ДЛЯ МЕНЕДЖЕРА-ПЛАНИРОВЩИКА
            if (isManagerPlanner) {
                // Распределение номеров по количеству артистов
                Map<Integer, Long> numbersByArtistsCount = numberService.getAllNumbers().stream()
                        .filter(n -> n.getPerformers() != null)
                        .collect(Collectors.groupingBy(
                                n -> n.getPerformers().size(),
                                Collectors.counting()
                        ));

                // Преобразуем в список
                List<Map<String, Object>> numbersDistribution = new ArrayList<>();
                numbersByArtistsCount.forEach((artistCount, numberCount) -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("artists", artistCount);
                    data.put("count", numberCount);
                    numbersDistribution.add(data);
                });

                // Сортируем по количеству артистов
                numbersDistribution.sort(Comparator.comparingInt(d -> (Integer) d.get("artists")));

                // Распределение представлений по количеству номеров
                Map<Integer, Long> performancesByNumbersCount = performanceService.getAllPerformances().stream()
                        .filter(p -> p.getNumbers() != null)
                        .collect(Collectors.groupingBy(
                                p -> p.getNumbers().size(),
                                Collectors.counting()
                        ));

                // Преобразуем в список
                List<Map<String, Object>> performancesDistribution = new ArrayList<>();
                performancesByNumbersCount.forEach((numbersCount, performanceCount) -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put("numbers", numbersCount);
                    data.put("count", performanceCount);
                    performancesDistribution.add(data);
                });

                // Сортируем по количеству номеров
                performancesDistribution.sort(Comparator.comparingInt(d -> (Integer) d.get("numbers")));

                // Базовые данные
                stats.put("numbersByArtistsCount", numbersByArtistsCount);
                stats.put("numbersDistribution", numbersDistribution);
                stats.put("performancesByNumbersCount", performancesByNumbersCount);
                stats.put("performancesDistribution", performancesDistribution);

                // Статистика по артистам
                long totalPerformersInNumbers = numberService.getAllNumbers().stream()
                        .filter(n -> n.getPerformers() != null)
                        .flatMap(n -> n.getPerformers().stream())
                        .distinct()
                        .count();

                double avgPerformersPerNumber = numberService.getAllNumbers().stream()
                        .filter(n -> n.getPerformers() != null && !n.getPerformers().isEmpty())
                        .mapToInt(n -> n.getPerformers().size())
                        .average()
                        .orElse(0.0);

                long numbersWithPerformers = numberService.getAllNumbers().stream()
                        .filter(n -> n.getPerformers() != null && !n.getPerformers().isEmpty())
                        .count();

                long numbersWithoutPerformers = numberService.getAllNumbers().stream()
                        .filter(n -> n.getPerformers() == null || n.getPerformers().isEmpty())
                        .count();

                stats.put("totalPerformersInNumbers", totalPerformersInNumbers);
                stats.put("avgPerformersPerNumber", String.format("%.1f", avgPerformersPerNumber));
                stats.put("numbersWithPerformers", numbersWithPerformers);
                stats.put("numbersWithoutPerformers", numbersWithoutPerformers);
            }

            // Передаем все данные в модель
            model.addAttribute("stats", stats);

            System.out.println("=== Данные переданы в модель ===");
            System.out.println("Роли: Admin=" + isAdmin +
                    ", Personnel=" + isManagerPersonnel +
                    ", Planner=" + isManagerPlanner);

            // Логирование для отладки
            if (isAdmin) {
                System.out.println("Админ данные: staffCount=" + stats.get("adminStaffCount") +
                        ", withAccounts=" + stats.get("adminWithAccounts") +
                        ", withoutAccounts=" + stats.get("adminWithoutAccounts"));
            }

            return "statistics";

        } catch (Exception e) {
            System.err.println("Ошибка в StatisticsController: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("error", "Ошибка: " + e.getMessage());
            return "error";
        }
    }
}