
package com.campusflow.campusflow.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session) {

        Long userId = (Long) session.getAttribute("loggedInUser");
        String role = (String) session.getAttribute("userRole");

        if (userId == null) {
            return "redirect:/login";
        }

        if ("ADMIN".equals(role)) {
            return "redirect:/admin";
        }

        if ("FACULTY".equals(role)) {
            return "redirect:/faculty";
        }

        if ("STUDENT".equals(role)) {
            return "dashboard";
        }

        session.invalidate();
        return "redirect:/login";
    }
}
