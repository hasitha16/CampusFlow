package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.entity.Booking;
import com.campusflow.campusflow.service.BookingService;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resources")
public class AvailabilityController {

    private final BookingService bookingService;

    public AvailabilityController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/{resourceId}/availability")
    public List<Map<String, Object>> getYearlyAvailability(
            @PathVariable Long resourceId,
            @RequestParam int year) {

        List<Booking> bookings =
                bookingService.getResourceBookingsForYear(
                        resourceId, year);

        return bookings.stream()
                .map(booking -> Map.<String, Object>of(
                        "startTime", booking.getStartTime().toString(),
                        "endTime", booking.getEndTime().toString()
                ))
                .toList();
    }
}