
package com.campusflow.campusflow.repository;

import com.campusflow.campusflow.entity.Booking;
import com.campusflow.campusflow.enums.BookingStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    List<Booking> findAllByOrderByStartTimeDesc();

    List<Booking> findByStatusOrderByStartTimeAsc(BookingStatus status);

    List<Booking> findByResourceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
            Long resourceId,
            BookingStatus status,
            LocalDateTime endTime,
            LocalDateTime startTime,
            Long bookingId
    );

    List<Booking> findByResourceIdAndStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            Long resourceId,
            BookingStatus status,
            LocalDateTime yearEnd,
            LocalDateTime yearStart
    );

    @Query("""
        SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END
        FROM Booking b
        WHERE b.resource.id = :resourceId
        AND b.status = :status
        AND b.startTime < :requestedEnd
        AND b.endTime > :requestedStart
    """)

    boolean existsOverlappingBooking(
            @Param("resourceId") Long resourceId,
            @Param("status") BookingStatus status,
            @Param("requestedStart") LocalDateTime requestedStart,
            @Param("requestedEnd") LocalDateTime requestedEnd
    );

    // Check overlapping bookings with selected statuses
    boolean existsByResourceIdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
            Long resourceId,
            Collection<BookingStatus> statuses,
            LocalDateTime endTime,
            LocalDateTime startTime
    );

    // Same check, but exclude the booking currently being approved
    boolean existsByResourceIdAndIdNotAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
            Long resourceId,
            Long bookingId,
            Collection<BookingStatus> statuses,
            LocalDateTime endTime,
            LocalDateTime startTime
    );

    boolean existsByResourceId(Long resourceId);
}
