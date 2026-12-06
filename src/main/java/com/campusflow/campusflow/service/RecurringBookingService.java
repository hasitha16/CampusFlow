package com.campusflow.campusflow.service;

import com.campusflow.campusflow.entity.*;
import com.campusflow.campusflow.enums.*;
import com.campusflow.campusflow.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

@Service
public class RecurringBookingService {

    private final BookingRepository bookingRepository;
    private final BookingSeriesRepository seriesRepository;
    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;

    public RecurringBookingService(
            BookingRepository bookingRepository,
            BookingSeriesRepository seriesRepository,
            UserRepository userRepository,
            ResourceRepository resourceRepository) {

        this.bookingRepository = bookingRepository;
        this.seriesRepository = seriesRepository;
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
    }

    @Transactional
    public List<Booking> createRecurringBooking(
            Long userId,
            Long resourceId,
            LocalDate startDate,
            LocalDate endDate,
            LocalTime startTime,
            LocalTime endTime,
            RecurrenceType recurrenceType,
            Set<DayOfWeek> selectedDays,
            String purpose) {

        // Validate dates and times
        if (startDate == null || endDate == null
                || startTime == null || endTime == null
                || !endDate.isAfter(startDate)
                && !endDate.isEqual(startDate)
                || startDate.isBefore(LocalDate.now())
                || endDate.isAfter(LocalDate.now().plusYears(1))) {
            throw new IllegalArgumentException("Invalid booking date range.");
        }

        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }

        if (!LocalDateTime.of(startDate, startTime).isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Booking must start in the future.");
        }

        if (recurrenceType == null) {
            throw new IllegalArgumentException("Select a recurrence pattern.");
        }

        if (recurrenceType == RecurrenceType.SELECTED_DAYS
                && (selectedDays == null || selectedDays.isEmpty())) {
            throw new IllegalArgumentException("Select at least one weekday.");
        }

        if (purpose == null || purpose.isBlank()) {
            throw new IllegalArgumentException("Please enter the purpose.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (user.getRole() != Role.FACULTY
                || user.getAccountStatus() != AccountStatus.VERIFIED) {
            throw new IllegalArgumentException("Verified faculty access required.");
        }

        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new IllegalArgumentException("Resource not found."));

        // Save the parent series
        BookingSeries series = new BookingSeries();
        series.setUser(user);
        series.setResource(resource);
        series.setStartDate(startDate);
        series.setEndDate(endDate);
        series.setStartTime(startTime);
        series.setEndTime(endTime);
        series.setRecurrenceType(recurrenceType);
        series.setSelectedDays(
                recurrenceType == RecurrenceType.SELECTED_DAYS
                        ? selectedDays : new HashSet<>()
        );
        series.setPurpose(purpose);

        series = seriesRepository.save(series);

        List<Booking> generatedBookings = new ArrayList<>();

        // Generate individual bookings
        for (LocalDate date = startDate;
             !date.isAfter(endDate);
             date = date.plusDays(1)) {

            boolean includeDate = switch (recurrenceType) {
                case DAILY -> true;
                case WEEKDAYS ->
                        date.getDayOfWeek().getValue() <= 5;
                case SELECTED_DAYS ->
                        selectedDays.contains(date.getDayOfWeek());
            };

            if (!includeDate) {
                continue;
            }

            LocalDateTime start = LocalDateTime.of(date, startTime);
            LocalDateTime end = LocalDateTime.of(date, endTime);

            Booking booking = new Booking();
            booking.setUser(user);
            booking.setResource(resource);
            booking.setSeries(series);
            booking.setStartTime(start);
            booking.setEndTime(end);
            booking.setPurpose(purpose);

            if (resource.getStatus() != ResourceStatus.AVAILABLE) {
                booking.setStatus(BookingStatus.REJECTED);
                booking.setRejectionReason("Resource is under maintenance.");
            } else if (bookingRepository.existsOverlappingBooking(
                    resourceId, BookingStatus.APPROVED, start, end)) {

                booking.setStatus(BookingStatus.REJECTED);
                booking.setRejectionReason(
                        "Resource already has an approved booking during this time."
                );
            } else {
                booking.setStatus(BookingStatus.PENDING);
            }

            generatedBookings.add(booking);
        }

        if (generatedBookings.isEmpty()) {
            throw new IllegalArgumentException(
                    "No dates match the selected recurrence pattern."
            );
        }

        return bookingRepository.saveAll(generatedBookings);
    }
}