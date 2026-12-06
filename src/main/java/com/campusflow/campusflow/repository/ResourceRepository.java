package com.campusflow.campusflow.repository;

import com.campusflow.campusflow.entity.Resource;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResourceRepository extends JpaRepository<Resource, Long> {
}
