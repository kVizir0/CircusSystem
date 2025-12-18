package com.example.demo.service;

import com.example.demo.circus.dto.UserCreateDto;
import com.example.demo.circus.entity.Position;
import com.example.demo.circus.entity.Staff;
import com.example.demo.circus.entity.User;
import com.example.demo.repository.StaffRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StaffRepository staffRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public List<User> getAllUsers() {
        return userRepository.findAllWithStaff();
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    public Optional<User> getUserByStaffId(Long staffId) {
        return userRepository.findByStaffId(staffId);
    }

    @Transactional
    public User createUser(UserCreateDto userDto) {
        // Проверяем, что пароли совпадают
        if (!userDto.getPassword().equals(userDto.getPasswordConfirm())) {
            throw new IllegalArgumentException("Пароли не совпадают");
        }

        // Проверяем уникальность логина
        if (userRepository.existsByUsername(userDto.getUsername())) {
            throw new IllegalArgumentException("Пользователь с таким логином уже существует");
        }

        // Находим сотрудника
        Staff staff = staffRepository.findById(userDto.getStaffId())
                .orElseThrow(() -> new IllegalArgumentException("Сотрудник не найден"));

        // Проверяем, что у сотрудника еще нет учетной записи
        if (staff.getUser() != null) {
            throw new IllegalArgumentException("У этого сотрудника уже есть учетная запись");
        }

        // Создаем пользователя
        User user = new User();
        user.setUsername(userDto.getUsername());
        user.setPassword(passwordEncoder.encode(userDto.getPassword()));
        user.setRole(userDto.getRole());
        user.setStaff(staff);

        return userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    public List<Staff> getEligibleStaffForAccount() {
        return staffRepository.findEligibleForUserAccount();
    }

    public List<Staff> getStaffWithoutAccounts() {
        return staffRepository.findByUserIsNull();
    }

    public boolean canCreateAccountForStaff(Long staffId) {
        Optional<Staff> staffOpt = staffRepository.findById(staffId);
        if (staffOpt.isEmpty()) return false;

        Staff staff = staffOpt.get();
        return isAdminPosition(staff.getPosition()) && staff.getUser() == null;
    }

    private boolean isAdminPosition(Position position) {
        if (position == null || position.getName() == null) return false;

        String positionName = position.getName().toLowerCase();
        return positionName.contains("администратор") ||
                positionName.contains("менеджер по подбору") ||
                positionName.contains("менеджер-планировщик");
    }

    @Transactional
    public User saveUser(User user) {
        return userRepository.save(user);
    }

    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Transactional
    public User updateUsername(String currentUsername, String newUsername, String currentPassword) {
        User user = userRepository.findByUsername(currentUsername)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));

        // Проверяем, что логин действительно меняется
        if (user.getUsername().equals(newUsername)) {
            return user; // Логин не меняется
        }

        // Проверяем уникальность нового логина
        if (userRepository.existsByUsername(newUsername)) {
            throw new IllegalArgumentException("Пользователь с таким логином уже существует");
        }

        // Проверяем текущий пароль
        if (currentPassword == null || currentPassword.isEmpty()) {
            throw new IllegalArgumentException("Для смены логина необходимо ввести текущий пароль");
        }

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Текущий пароль неверен");
        }

        user.setUsername(newUsername);
        return userRepository.save(user);
    }

    public boolean validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        return password.length() >= 6;
    }

    public boolean isUsernameAvailable(String username) {
        return !userRepository.existsByUsername(username);
    }

    @Transactional
    public User updatePassword(String username, String currentPassword, String newPassword, String confirmPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));

        // Проверка текущего пароля
        if (currentPassword == null || currentPassword.isEmpty()) {
            System.out.println("ERROR: Current password is empty");
            throw new IllegalArgumentException("Введите текущий пароль");
        }

        boolean passwordMatches = passwordEncoder.matches(currentPassword, user.getPassword());
        System.out.println("Password matches: " + passwordMatches);

        if (!passwordMatches) {
            throw new IllegalArgumentException("Текущий пароль неверен");
        }

        // Проверка нового пароля
        if (newPassword == null || newPassword.isEmpty()) {
            System.out.println("ERROR: New password is empty");
            throw new IllegalArgumentException("Введите новый пароль");
        }

        if (newPassword.length() < 6) {
            System.out.println("ERROR: New password too short: " + newPassword.length());
            throw new IllegalArgumentException("Новый пароль должен быть не менее 6 символов");
        }

        // Проверка подтверждения
        if (!newPassword.equals(confirmPassword)) {
            System.out.println("ERROR: Passwords don't match");
            throw new IllegalArgumentException("Новый пароль и подтверждение не совпадают");
        }

        // Нельзя использовать старый пароль
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            System.out.println("ERROR: New password same as old");
            throw new IllegalArgumentException("Новый пароль должен отличаться от текущего");
        }

        System.out.println("Updating password for user: " + username);
        String encodedPassword = passwordEncoder.encode(newPassword);
        user.setPassword(encodedPassword);

        User savedUser = userRepository.save(user);
        System.out.println("Password updated successfully");

        return savedUser;
    }
}