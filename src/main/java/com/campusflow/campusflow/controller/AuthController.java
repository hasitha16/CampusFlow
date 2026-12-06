
package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.entity.User;
import com.campusflow.campusflow.enums.Role;
import com.campusflow.campusflow.enums.AccountStatus;
import com.campusflow.campusflow.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;

import java.util.Locale;
import java.util.regex.Pattern;

@Controller
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private static final Pattern UNIVERSITY_EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@anits\\.edu\\.in$");

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Student registration page
    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    // Student registration
    @PostMapping("/register")
    public String register(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            Model model) {

        name = name.trim();
        email = email.trim().toLowerCase(Locale.ROOT);

        if (!UNIVERSITY_EMAIL.matcher(email).matches()) {
            model.addAttribute("error",
                    "Please use your official ANITS email address (@anits.edu.in).");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            return "register";
        }

        if (password.length() < 8) {
            model.addAttribute("error",
                    "Password must contain at least 8 characters.");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            return "register";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error",
                    "Password and Confirm Password do not match!");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            return "register";
        }

        if (userRepository.findByEmail(email).isPresent()) {
            model.addAttribute("error", "Email already registered!");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            return "register";
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(Role.STUDENT);
        user.setAccountStatus(AccountStatus.VERIFIED);

        userRepository.save(user);

        return "redirect:/login?portal=STUDENT";
    }

    // Faculty registration page
    @GetMapping("/register/faculty")
    public String facultyRegisterPage() {
        return "faculty-register";
    }

    // Faculty registration
    @PostMapping("/register/faculty")
    public String registerFaculty(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            @RequestParam String department,
            @RequestParam String employeeId,
            Model model) {

        name = name.trim();
        email = email.trim().toLowerCase(Locale.ROOT);

        if (!UNIVERSITY_EMAIL.matcher(email).matches()) {
            model.addAttribute("error",
                    "Please use your official ANITS email address (@anits.edu.in).");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            model.addAttribute("department", department);
            model.addAttribute("employeeId", employeeId);
            return "faculty-register";
        }

        if (password.length() < 8) {
            model.addAttribute("error",
                    "Password must contain at least 8 characters.");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            model.addAttribute("department", department);
            model.addAttribute("employeeId", employeeId);
            return "faculty-register";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error",
                    "Password and Confirm Password do not match!");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            model.addAttribute("department", department);
            model.addAttribute("employeeId", employeeId);
            return "faculty-register";
        }

        if (userRepository.findByEmail(email).isPresent()) {
            model.addAttribute("error", "Email already registered!");
            model.addAttribute("name", name);
            model.addAttribute("email", email);
            model.addAttribute("department", department);
            model.addAttribute("employeeId", employeeId);
            return "faculty-register";
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(Role.FACULTY);
        user.setDepartment(department);
        user.setEmployeeId(employeeId);
        user.setAccountStatus(AccountStatus.PENDING);

        userRepository.save(user);

        return "redirect:/login?portal=FACULTY&registered=true";
    }

    // Login page
    @GetMapping("/login")
    public String loginPage(
            @RequestParam(defaultValue = "STUDENT") String portal,
            Model model) {

        if (!portal.equals("STUDENT")
                && !portal.equals("ADMIN")
                && !portal.equals("FACULTY")) {
            return "redirect:/";
        }

        model.addAttribute("portal", portal);
        return "login";
    }

    // Login processing
    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam(defaultValue = "STUDENT") String portal,
            HttpSession session,
            Model model) {

        if (!portal.equals("STUDENT")
                && !portal.equals("ADMIN")
                && !portal.equals("FACULTY")) {
            return "redirect:/";
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null ||
                !passwordEncoder.matches(password, user.getPassword())) {

            model.addAttribute("error", "Invalid email or password");
            model.addAttribute("portal", portal);
            return "login";
        }

        if (!user.getRole().name().equals(portal)) {
            model.addAttribute("error",
                    "This account does not belong to the selected portal.");
            model.addAttribute("portal", portal);
            return "login";
        }

        // Faculty verification check
        if (user.getRole() == Role.FACULTY
                && user.getAccountStatus() != AccountStatus.VERIFIED) {

            String message = user.getAccountStatus() == AccountStatus.PENDING
                    ? "Your account is awaiting admin verification."
                    : "Your faculty registration was rejected. Please contact the administrator.";

            model.addAttribute("error", message);
            model.addAttribute("portal", portal);
            return "login";
        }

        session.setAttribute("loggedInUser", user.getId());
        session.setAttribute("userName", user.getName());
        session.setAttribute("userRole", user.getRole().name());

        if (user.getRole() == Role.ADMIN) {
            return "redirect:/admin";
        }

        if (user.getRole() == Role.FACULTY) {
            return "redirect:/faculty";
        }

        return "redirect:/dashboard";
    }

    // Logout
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
