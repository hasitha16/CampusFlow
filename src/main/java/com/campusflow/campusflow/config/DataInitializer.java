package com.campusflow.campusflow.config;

import com.campusflow.campusflow.entity.Resource;
import com.campusflow.campusflow.enums.ResourceStatus;
import com.campusflow.campusflow.repository.ResourceRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initializeResources(ResourceRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                addResource(repository, "Seminar Hall A", "HALL", "Block A", 100);
                addResource(repository, "Computer Lab 1", "LAB", "Block B", 40);
                addResource(repository, "Conference Room", "MEETING ROOM", "Block C", 20);
                addResource(repository, "Projector 01", "EQUIPMENT", "Admin Office", 1);
            }
        };
    }

    private void addResource(ResourceRepository repository,
                             String name, String category,
                             String location, int capacity) {
        Resource resource = new Resource();
        resource.setName(name);
        resource.setCategory(category);
        resource.setLocation(location);
        resource.setCapacity(capacity);
        resource.setStatus(ResourceStatus.AVAILABLE);
        repository.save(resource);
    }
}
