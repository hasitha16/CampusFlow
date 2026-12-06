package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.entity.User;
import com.campusflow.campusflow.enums.Role;
import com.campusflow.campusflow.repository.UserRepository;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FacultyController {

    private final UserRepository userRepository;

    public FacultyController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/faculty")
    public String facultyDashboard(HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/login";
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null || user.getRole() != Role.FACULTY) {
            return "redirect:/";
        }

        model.addAttribute("user", user);

        return "faculty-dashboard";
    }
}