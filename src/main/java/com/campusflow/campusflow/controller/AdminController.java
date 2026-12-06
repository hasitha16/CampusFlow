package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.entity.Booking;
import com.campusflow.campusflow.entity.User;
import com.campusflow.campusflow.enums.AccountStatus;
import com.campusflow.campusflow.enums.BookingStatus;
import com.campusflow.campusflow.enums.Role;
import com.campusflow.campusflow.repository.BookingRepository;
import com.campusflow.campusflow.repository.ResourceRepository;
import com.campusflow.campusflow.repository.UserRepository;
import com.campusflow.campusflow.service.BookingService;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
public class AdminController {

    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final ResourceRepository resourceRepository;
    private final UserRepository userRepository;

    public AdminController(
            BookingRepository bookingRepository,
            BookingService bookingService,
            ResourceRepository resourceRepository,
            UserRepository userRepository) {

        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
        this.resourceRepository = resourceRepository;
        this.userRepository = userRepository;
    }

    /**
     * Represents a connected group of overlapping bookings for one resource.
     * A group may contain three or more bookings.
     */
    public record ConflictGroup(
            Long resourceId,
            String resourceName,
            LocalDateTime overlapStart,
            LocalDateTime overlapEnd,
            List<Booking> bookings
    ) {}

    @GetMapping("/admin")
    public String dashboard(
            HttpSession session,
            Model model,
            @RequestParam(required = false) String resource,
            @RequestParam(required = false) String status) {

        Long userId = (Long) session.getAttribute("loggedInUser");
        String role = (String) session.getAttribute("userRole");

        if (userId == null) {
            return "redirect:/login?portal=ADMIN";
        }

        if (!"ADMIN".equals(role)) {

            if ("FACULTY".equals(role)) {
                return "redirect:/faculty";
            }

            if ("STUDENT".equals(role)) {
                return "redirect:/dashboard";
            }

            return "redirect:/login";
        }

        // Fetch bookings once for the dashboard and history.
        List<Booking> bookings =
                bookingRepository.findAllByOrderByStartTimeDesc();

        List<Booking> pendingBookings =
                bookingRepository.findByStatusOrderByStartTimeAsc(
                        BookingStatus.PENDING);

        // History filters.
        model.addAttribute("resources", resourceRepository.findAll());
        model.addAttribute("selectedResource", resource);
        model.addAttribute("selectedStatus", status);

        List<Booking> filteredBookings = bookings.stream()
                .filter(booking ->
                        resource == null || resource.isBlank()
                                || String.valueOf(booking.getResource().getId())
                                        .equals(resource))
                .filter(booking ->
                        status == null || status.isBlank()
                                || booking.getStatus().name().equals(status))
                .toList();

        model.addAttribute("filteredBookings", filteredBookings);

        // Build connected overlap groups, separately for each resource.
        List<ConflictGroup> conflictGroups = new ArrayList<>();
        Set<Long> pendingIdsInConflicts = new HashSet<>();

        Map<Long, List<Booking>> bookingsByResource = bookings.stream()
                .filter(this::isRelevantForConflict)
                .collect(Collectors.groupingBy(
                        booking -> booking.getResource().getId()
                ));

        for (Map.Entry<Long, List<Booking>> entry :
                bookingsByResource.entrySet()) {

            List<Booking> resourceBookings = entry.getValue();
            resourceBookings.sort(
                    Comparator.comparing(Booking::getStartTime)
            );

            List<Booking> currentGroup = new ArrayList<>();
            LocalDateTime groupStart = null;
            LocalDateTime groupEnd = null;

            for (Booking booking : resourceBookings) {

                if (currentGroup.isEmpty()) {
                    currentGroup.add(booking);
                    groupStart = booking.getStartTime();
                    groupEnd = booking.getEndTime();

                } else if (booking.getStartTime().isBefore(groupEnd)) {
                    // This booking overlaps the current connected group.
                    currentGroup.add(booking);

                    if (booking.getEndTime().isAfter(groupEnd)) {
                        groupEnd = booking.getEndTime();
                    }

                } else {
                    addConflictGroup(
                            currentGroup,
                            groupStart,
                            groupEnd,
                            conflictGroups,
                            pendingIdsInConflicts
                    );

                    currentGroup = new ArrayList<>();
                    currentGroup.add(booking);
                    groupStart = booking.getStartTime();
                    groupEnd = booking.getEndTime();
                }
            }

            // Save the final group for this resource.
            addConflictGroup(
                    currentGroup,
                    groupStart,
                    groupEnd,
                    conflictGroups,
                    pendingIdsInConflicts
            );
        }

        // Pending bookings not included in any conflict group.
        List<Booking> standalonePendingBookings = pendingBookings.stream()
                .filter(booking ->
                        !pendingIdsInConflicts.contains(booking.getId()))
                .toList();

        // Data for Thymeleaf.
        model.addAttribute("bookings", bookings);
        model.addAttribute("pendingBookings", pendingBookings);
        model.addAttribute("standalonePendingBookings",
                standalonePendingBookings);

        model.addAttribute("pendingCount", pendingBookings.size());

        model.addAttribute("approvedCount",
                bookingRepository.findByStatusOrderByStartTimeAsc(
                        BookingStatus.APPROVED).size());

        model.addAttribute("conflictGroups", conflictGroups);
        model.addAttribute("conflictCount", conflictGroups.size());

        // Pending faculty accounts for verification.
        List<User> pendingFaculty =
                userRepository.findByRoleAndAccountStatusOrderByNameAsc(
                        Role.FACULTY,
                        AccountStatus.PENDING);

        model.addAttribute("pendingFaculty", pendingFaculty);
        model.addAttribute("pendingFacultyCount", pendingFaculty.size());

        return "admin";
    }

    private boolean isRelevantForConflict(Booking booking) {
        return booking.getStatus() == BookingStatus.PENDING
                || booking.getStatus() == BookingStatus.APPROVED;
    }

    private void addConflictGroup(
            List<Booking> group,
            LocalDateTime groupStart,
            LocalDateTime groupEnd,
            List<ConflictGroup> conflictGroups,
            Set<Long> pendingIdsInConflicts) {

        if (group.size() < 2) {
            return;
        }

        boolean hasPending = group.stream()
                .anyMatch(booking ->
                        booking.getStatus() == BookingStatus.PENDING);

        if (!hasPending) {
            return;
        }

        for (Booking booking : group) {
            if (booking.getStatus() == BookingStatus.PENDING) {
                pendingIdsInConflicts.add(booking.getId());
            }
        }

        Booking firstBooking = group.get(0);

        conflictGroups.add(new ConflictGroup(
                firstBooking.getResource().getId(),
                firstBooking.getResource().getName(),
                groupStart,
                groupEnd,
                new ArrayList<>(group)
        ));
    }

    @PostMapping("/admin/bookings/{id}/approve")
    public String approveBooking(
            @PathVariable Long id,
            HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        try {
            bookingService.approveBooking(id);
        } catch (IllegalArgumentException e) {
            return "redirect:/admin?error=approval";
        }

        return "redirect:/admin?success=approved";
    }

    @PostMapping("/admin/bookings/{id}/reject")
    public String rejectBooking(
            @PathVariable Long id,
            HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        try {
            bookingService.rejectBooking(id);
        } catch (IllegalArgumentException e) {
            return "redirect:/admin?error=rejection";
        }

        return "redirect:/admin?success=rejected";
    }

    @PostMapping("/admin/faculty/{id}/verify")
    public String verifyFaculty(
            @PathVariable Long id,
            HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        User faculty = userRepository.findById(id).orElse(null);

        if (faculty == null
                || faculty.getRole() != Role.FACULTY
                || faculty.getAccountStatus() != AccountStatus.PENDING) {
            return "redirect:/admin?error=faculty";
        }

        faculty.setAccountStatus(AccountStatus.VERIFIED);
        userRepository.save(faculty);

        return "redirect:/admin?success=facultyVerified";
    }

    @PostMapping("/admin/faculty/{id}/reject")
    public String rejectFaculty(
            @PathVariable Long id,
            HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        User faculty = userRepository.findById(id).orElse(null);

        if (faculty == null
                || faculty.getRole() != Role.FACULTY
                || faculty.getAccountStatus() != AccountStatus.PENDING) {
            return "redirect:/admin?error=faculty";
        }

        faculty.setAccountStatus(AccountStatus.REJECTED);
        userRepository.save(faculty);

        return "redirect:/admin?success=facultyRejected";
    }

    private boolean isAdmin(HttpSession session) {
        return session.getAttribute("loggedInUser") != null
                && "ADMIN".equals(session.getAttribute("userRole"));
    }
}
