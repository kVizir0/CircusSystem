package com.example.demo.controller;

import com.example.demo.service.PositionService;
import com.example.demo.service.StaffService;
import com.example.demo.service.UserService;
import com.example.demo.service.NumberService;
import com.example.demo.service.PerformanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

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

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        String username = auth.getName();
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_ADMIN"));
        boolean isManagerPersonnel = auth.getAuthorities().stream()
                .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_MANAGER_PERSONNEL"));
        boolean isManagerPlanner = auth.getAuthorities().stream()
                .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals("ROLE_MANAGER_PLANNER"));

        model.addAttribute("username", username);
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("isManagerPersonnel", isManagerPersonnel);
        model.addAttribute("isManagerPlanner", isManagerPlanner);

        // Только минимальная статистика
        model.addAttribute("positionCount", positionService.getAllPositions().size());
        model.addAttribute("staffCount", staffService.getAllStaff().size());
        model.addAttribute("userCount", userService.getAllUsers().size());
        model.addAttribute("numberCount", numberService.getAllNumbers().size());
        model.addAttribute("performanceCount", performanceService.getAllPerformances().size());

        model.addAttribute("activePage", "dashboard");
        return "dashboard";
    }
}