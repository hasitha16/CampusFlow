package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.enums.*;
import com.campusflow.campusflow.repository.*;
import com.campusflow.campusflow.service.RecurringBookingService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.util.Set;

@Controller
public class RecurringBookingController {

    private final RecurringBookingService recurringBookingService;
    private final ResourceRepository resourceRepository;
    private final UserRepository userRepository;

    public RecurringBookingController(
            RecurringBookingService recurringBookingService,
            ResourceRepository resourceRepository,
            UserRepository userRepository) {

        this.recurringBookingService = recurringBookingService;
        this.resourceRepository = resourceRepository;
        this.userRepository = userRepository;
    }

    private boolean isVerifiedFaculty(HttpSession session) {
        Long userId = (Long) session.getAttribute("loggedInUser");

        if (userId == null) return false;

        return userRepository.findById(userId)
                .map(user -> user.getRole() == Role.FACULTY
                        && user.getAccountStatus() == AccountStatus.VERIFIED)
                .orElse(false);
    }

    @GetMapping("/faculty/book-recurring")
    public String showRecurringForm(
            HttpSession session, Model model) {

        if (!isVerifiedFaculty(session)) {
            return "redirect:/login";
        }

        model.addAttribute("resources", resourceRepository.findAll());

        return "recurring-booking";
    }

    @PostMapping("/faculty/book-recurring")
    public String submitRecurringBooking(
            @RequestParam Long resourceId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @RequestParam LocalTime startTime,
            @RequestParam LocalTime endTime,
            @RequestParam RecurrenceType recurrenceType,
            @RequestParam(required = false) Set<DayOfWeek> selectedDays,
            @RequestParam String purpose,
            HttpSession session,
            Model model) {

        if (!isVerifiedFaculty(session)) {
            return "redirect:/login";
        }

        Long userId = (Long) session.getAttribute("loggedInUser");

        try {
            recurringBookingService.createRecurringBooking(
                    userId,
                    resourceId,
                    startDate,
                    endDate,
                    startTime,
                    endTime,
                    recurrenceType,
                    selectedDays,
                    purpose
            );

            return "redirect:/my-bookings";

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());
            model.addAttribute("resources", resourceRepository.findAll());

            return "recurring-booking";
        }
    }
}