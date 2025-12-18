package com.example.demo.controller;

import com.example.demo.circus.dto.ChangePasswordDto;
import com.example.demo.circus.dto.ChangeUsernameDto;
import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ProfileController {

    @Autowired
    private UserService userService;

    @GetMapping("/profile")
    public String profilePage(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        var user = userService.getUserByUsername(username)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        ChangeUsernameDto usernameDto = new ChangeUsernameDto();
        usernameDto.setUsername(user.getUsername());

        ChangePasswordDto passwordDto = new ChangePasswordDto();

        model.addAttribute("usernameDto", usernameDto);
        model.addAttribute("passwordDto", passwordDto);
        model.addAttribute("activePage", "profile");
        model.addAttribute("username", username);

        return "profile/edit";
    }

    @PostMapping("/profile/update-username")
    public String updateUsername(@Valid @ModelAttribute("usernameDto") ChangeUsernameDto usernameDto,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes,
                                 HttpServletRequest request,
                                 HttpServletResponse response) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();

        // Добавляем проверку, что новый логин должен отличаться от текущего
        if (currentUsername.equals(usernameDto.getUsername())) {
            bindingResult.rejectValue("username", "username.same",
                    "Новый логин должен отличаться от текущего");
        }

        if (bindingResult.hasErrors()) {
            ChangePasswordDto passwordDto = new ChangePasswordDto();
            model.addAttribute("passwordDto", passwordDto);
            model.addAttribute("username", currentUsername);
            model.addAttribute("activePage", "profile");
            model.addAttribute("activeTab", "username");
            return "profile/edit";
        }

        try {
            userService.updateUsername(
                    currentUsername,
                    usernameDto.getUsername(),
                    usernameDto.getCurrentPassword()
            );

            if (!currentUsername.equals(usernameDto.getUsername())) {
                new SecurityContextLogoutHandler().logout(request, response, auth);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Логин успешно изменен. Пожалуйста, войдите с новым логином.");
                return "redirect:/login?usernameChanged=true";
            }

            redirectAttributes.addFlashAttribute("successMessage", "Логин успешно обновлен");
            redirectAttributes.addFlashAttribute("activeTab", "username");

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("activeTab", "username");
            redirectAttributes.addFlashAttribute("usernameDto", usernameDto);
        }

        return "redirect:/profile";
    }

    @PostMapping("/profile/update-password")
    public String updatePassword(@Valid @ModelAttribute("passwordDto") ChangePasswordDto passwordDto,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes,
                                 HttpServletRequest request,
                                 HttpServletResponse response) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        if (bindingResult.hasErrors()) {
            ChangeUsernameDto usernameDto = new ChangeUsernameDto();
            usernameDto.setUsername(username);

            model.addAttribute("usernameDto", usernameDto);
            model.addAttribute("username", username);
            model.addAttribute("activePage", "profile");
            model.addAttribute("activeTab", "password");
            return "profile/edit";
        }

        try {
            userService.updatePassword(
                    username,
                    passwordDto.getCurrentPassword(),
                    passwordDto.getNewPassword(),
                    passwordDto.getConfirmPassword()
            );

            new SecurityContextLogoutHandler().logout(request, response, auth);
            return "redirect:/login?passwordChanged=true";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("activeTab", "password");
            redirectAttributes.addFlashAttribute("passwordDto", passwordDto);
            return "redirect:/profile";
        }
    }
}