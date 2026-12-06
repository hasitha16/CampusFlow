
package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.repository.ResourceRepository;
import com.campusflow.campusflow.service.BookingService;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Map;

@Controller
public class BookingController {

    private final BookingService bookingService;
    private final ResourceRepository resourceRepository;

    public BookingController(BookingService bookingService,
                             ResourceRepository resourceRepository) {
        this.bookingService = bookingService;
        this.resourceRepository = resourceRepository;
    }

    @GetMapping("/book/{id}")
    public String bookingPage(@PathVariable Long id,
                              HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/login";
        }

        model.addAttribute("resource",
                resourceRepository.findById(id).orElseThrow());

        return "booking";
    }

    // Live availability check
    @GetMapping("/book/{id}/availability")
    @ResponseBody
    public Map<String, Object> checkAvailability(
            @PathVariable Long id,
            @RequestParam String startTime,
            @RequestParam String endTime,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("loggedInUser");

        if (userId == null) {
            return Map.of(
                    "available", false,
                    "message", "Please log in to check availability."
            );
        }

        try {
            LocalDateTime start = LocalDateTime.parse(startTime);
            LocalDateTime end = LocalDateTime.parse(endTime);

            boolean available =
                    bookingService.isResourceAvailable(id, start, end);

            return Map.of(
                    "available", available,
                    "message", available
                            ? "This resource is available for your selected time."
                            : "This resource is unavailable for your selected time."
            );

        } catch (DateTimeParseException e) {
            return Map.of(
                    "available", false,
                    "message", "Please enter valid start and end times."
            );
        } catch (IllegalArgumentException e) {
            return Map.of(
                    "available", false,
                    "message", e.getMessage()
            );
        }
    }

    @PostMapping("/book/{id}")
    public String submitBooking(@PathVariable Long id,
                                @RequestParam String startTime,
                                @RequestParam String endTime,
                                @RequestParam String purpose,
                                HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/login";
        }

        try {
            bookingService.createBooking(
                    userId,
                    id,
                    LocalDateTime.parse(startTime),
                    LocalDateTime.parse(endTime),
                    purpose
            );

            return "redirect:/my-bookings";

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("resource",
                    resourceRepository.findById(id).orElseThrow());

            return "booking";
        }
    }

    @GetMapping("/my-bookings")
    public String myBookings(HttpSession session, Model model) {

        Long userId = (Long) session.getAttribute("loggedInUser");

        if (userId == null) {
            return "redirect:/login";
        }

        model.addAttribute("bookings",
                bookingService.getUserBookings(userId));

        return "my-bookings";
    }
}
