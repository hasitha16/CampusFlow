package com.campusflow.campusflow.repository;

import com.campusflow.campusflow.entity.BookingSeries;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingSeriesRepository
        extends JpaRepository<BookingSeries, Long> {

    List<BookingSeries> findByUserIdOrderByStartDateDesc(Long userId);
}