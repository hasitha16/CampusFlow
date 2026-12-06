
package com.campusflow.campusflow.service;

import com.campusflow.campusflow.entity.*;
import com.campusflow.campusflow.enums.*;
import com.campusflow.campusflow.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;

    public BookingService(
            BookingRepository bookingRepository,
            UserRepository userRepository,
            ResourceRepository resourceRepository) {

        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.resourceRepository = resourceRepository;
    }

    // Check whether a resource is available
    public boolean isResourceAvailable(
            Long resourceId,
            LocalDateTime start,
            LocalDateTime end) {

        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Resource not found."));

        if (resource.getStatus() != ResourceStatus.AVAILABLE) {
            return false;
        }

        if (start == null || end == null
                || !end.isAfter(start)
                || !start.isAfter(LocalDateTime.now())) {
            return false;
        }

        boolean alreadyBooked =
                bookingRepository.existsOverlappingBooking(
                        resourceId,
                        BookingStatus.APPROVED,
                        start,
                        end
                );

        return !alreadyBooked;
    }

    // Create a new booking
    @Transactional
    public void createBooking(
            Long userId,
            Long resourceId,
            LocalDateTime start,
            LocalDateTime end,
            String purpose) {

        if (start == null || end == null
                || !end.isAfter(start)
                || !start.isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Invalid booking date or time.");
        }

        if (purpose == null || purpose.isBlank()) {
            throw new IllegalArgumentException(
                    "Please enter the purpose of booking.");
        }

        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Resource not found."));

        if (resource.getStatus() != ResourceStatus.AVAILABLE) {
            throw new IllegalArgumentException(
                    "Resource is under maintenance.");
        }

        // Check whether an approved booking overlaps
        boolean conflict =
                bookingRepository.existsOverlappingBooking(
                        resourceId,
                        BookingStatus.APPROVED,
                        start,
                        end
                );

        if (conflict) {
            throw new IllegalArgumentException(
                    "This resource is already booked during that time.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found."));

        Booking booking = new Booking();

        booking.setUser(user);
        booking.setResource(resource);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setPurpose(purpose);
        booking.setStatus(BookingStatus.PENDING);

        bookingRepository.save(booking);
    }

    // Get all bookings made by a particular user
    public List<Booking> getUserBookings(Long userId) {

        return bookingRepository.findByUserId(userId);
    }

    // Approve a pending booking
    @Transactional
    public void approveBooking(Long bookingId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found."));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalArgumentException(
                    "Only pending bookings can be approved.");
        }

        Long resourceId = booking.getResource().getId();

        // Check for an existing approved conflict
        boolean approvedConflict =
                bookingRepository.existsOverlappingBooking(
                        resourceId,
                        BookingStatus.APPROVED,
                        booking.getStartTime(),
                        booking.getEndTime()
                );

        if (approvedConflict) {
            throw new IllegalArgumentException(
                    "This resource is already booked during that time.");
        }

        // Find other overlapping pending bookings
        List<Booking> conflictingPendingBookings =
                bookingRepository
                .findByResourceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                        resourceId,
                        BookingStatus.PENDING,
                        booking.getEndTime(),
                        booking.getStartTime(),
                        bookingId
                );

        for (Booking otherBooking : conflictingPendingBookings) {

            // Don't reject another occurrence from the same series
            if (booking.getSeries() != null
                    && otherBooking.getSeries() != null
                    && booking.getSeries().getId()
                            .equals(otherBooking.getSeries().getId())) {
                continue;
            }

            otherBooking.setStatus(BookingStatus.REJECTED);
            otherBooking.setRejectionReason(
                    "Another booking request for this resource was approved."
            );
        }

        bookingRepository.saveAll(conflictingPendingBookings);

        booking.setStatus(BookingStatus.APPROVED);
        booking.setRejectionReason(null);

        bookingRepository.save(booking);
    }

    // Reject a pending booking
    @Transactional
    public void rejectBooking(Long bookingId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found."));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalArgumentException(
                    "Only pending bookings can be rejected.");
        }

        booking.setStatus(BookingStatus.REJECTED);
        booking.setRejectionReason("Rejected by administrator.");

        bookingRepository.save(booking);
    }

    // Cancel a booking made by a user
    @Transactional
    public void cancelBooking(Long bookingId, Long userId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found."));

        if (!booking.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException(
                    "You cannot cancel someone else's booking.");
        }

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new IllegalArgumentException(
                    "Only pending bookings can be cancelled.");
        }

        booking.setStatus(BookingStatus.CANCELLED);

        bookingRepository.save(booking);
    }

    public List<Booking> getResourceBookingsForYear(
            Long resourceId, int year) {

        if (year < 2000 || year > 2100) {
            throw new IllegalArgumentException("Invalid calendar year.");
        }

        // Verify that the resource exists
        resourceRepository.findById(resourceId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Resource not found."));

        LocalDateTime yearStart =
                LocalDate.of(year, 1, 1).atStartOfDay();

        LocalDateTime yearEnd =
                LocalDate.of(year + 1, 1, 1).atStartOfDay();

        return bookingRepository
                .findByResourceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                        resourceId,
                        BookingStatus.APPROVED,
                        yearEnd,
                        yearStart
                );
    }
}
