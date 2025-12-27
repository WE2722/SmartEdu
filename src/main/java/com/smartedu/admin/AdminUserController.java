package com.smartedu.admin;

import com.smartedu.auth.Role;
import com.smartedu.auth.User;
import com.smartedu.auth.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {
    
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    
    public AdminUserController(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }
    
    @GetMapping
    public String listUsers(Model model) {
        List<User> users = userService.findAll();
        model.addAttribute("users", users);
        model.addAttribute("totalUsers", users.size());
        model.addAttribute("totalStudents", userService.findAllStudents().size());
        model.addAttribute("totalAdmins", users.size() - userService.findAllStudents().size());
        return "admin/users/list";
    }
    
    @GetMapping("/{id}")
    public String viewUser(@PathVariable Long id, Model model) {
        User user = userService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        model.addAttribute("user", user);
        return "admin/users/view";
    }
    
    @GetMapping("/new")
    public String newUserForm(Model model) {
        model.addAttribute("user", new User());
        model.addAttribute("roles", Role.values());
        return "admin/users/form";
    }
    
    @PostMapping
    public String createUser(@ModelAttribute User user, 
                            @RequestParam(required = false) String role,
                            RedirectAttributes redirectAttributes) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        if ("ADMIN".equals(role)) {
            user.setRoles(Set.of(Role.ROLE_ADMIN));
        } else {
            user.setRoles(Set.of(Role.ROLE_STUDENT));
        }
        userService.save(user);
        redirectAttributes.addFlashAttribute("successMessage", "User created successfully");
        return "redirect:/admin/users";
    }
    
    @GetMapping("/{id}/edit")
    public String editUserForm(@PathVariable Long id, Model model) {
        User user = userService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        model.addAttribute("user", user);
        model.addAttribute("roles", Role.values());
        return "admin/users/form";
    }
    
    @PostMapping("/{id}")
    public String updateUser(@PathVariable Long id, 
                            @ModelAttribute User userForm,
                            @RequestParam(required = false) String newPassword,
                            RedirectAttributes redirectAttributes) {
        User user = userService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        
        user.setFirstName(userForm.getFirstName());
        user.setLastName(userForm.getLastName());
        user.setEmail(userForm.getEmail());
        user.setEnabled(userForm.isEnabled());
        
        if (newPassword != null && !newPassword.isBlank()) {
            user.setPassword(passwordEncoder.encode(newPassword));
        }
        
        userService.save(user);
        redirectAttributes.addFlashAttribute("successMessage", "User updated successfully");
        return "redirect:/admin/users";
    }
    
    @PostMapping("/{id}/toggle")
    public String toggleUserStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        User user = userService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        user.setEnabled(!user.isEnabled());
        userService.save(user);
        redirectAttributes.addFlashAttribute("successMessage", 
            user.isEnabled() ? "User enabled" : "User disabled");
        return "redirect:/admin/users";
    }
    
    @PostMapping("/{id}/delete")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        User user = userService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        userService.deleteUser(id);
        redirectAttributes.addFlashAttribute("successMessage", "User '" + user.getFullName() + "' deleted successfully");
        return "redirect:/admin/users";
    }
}
