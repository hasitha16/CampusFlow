package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.entity.User;
import com.campusflow.campusflow.entity.Booking;
import com.campusflow.campusflow.enums.BookingStatus;
import com.campusflow.campusflow.repository.UserRepository;
import com.campusflow.campusflow.service.BookingService;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@Controller
public class ProfileController {

    private final UserRepository userRepository;
    private final BookingService bookingService;

    public ProfileController(UserRepository userRepository,
                             BookingService bookingService) {
        this.userRepository = userRepository;
        this.bookingService = bookingService;
    }

    @GetMapping("/profile")
    public String showProfile(HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/login";
        }

        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            session.invalidate();
            return "redirect:/login";
        }

        List<Booking> bookings = bookingService.getUserBookings(userId);

        model.addAttribute("user", user);
        model.addAttribute("bookings", bookings);

        model.addAttribute("pendingCount",
                bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count());

        model.addAttribute("approvedCount",
                bookings.stream().filter(b -> b.getStatus() == BookingStatus.APPROVED).count());

        model.addAttribute("rejectedCount",
                bookings.stream().filter(b -> b.getStatus() == BookingStatus.REJECTED).count());

        return "profile";
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancelBooking(@PathVariable Long id,
                                HttpSession session) {

        Long userId = (Long) session.getAttribute("loggedInUser");

        if (userId == null ||
            !"STUDENT".equals(session.getAttribute("userRole"))) {
            return "redirect:/login";
        }

        try {
            bookingService.cancelBooking(id, userId);
        } catch (IllegalArgumentException e) {
            return "redirect:/profile?error=cancel";
        }

        return "redirect:/profile?success=cancelled";
    }
}