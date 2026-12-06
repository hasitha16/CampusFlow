package com.campusflow.campusflow.service;

import com.campusflow.campusflow.entity.Resource;
import com.campusflow.campusflow.enums.ResourceStatus;
import com.campusflow.campusflow.repository.ResourceRepository;
import com.campusflow.campusflow.repository.BookingRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ResourceService {

    private final ResourceRepository repository;
    private final BookingRepository bookingRepository;

    public ResourceService(ResourceRepository repository,
                           BookingRepository bookingRepository) {
        this.repository = repository;
        this.bookingRepository = bookingRepository;
    }

    public List<Resource> getAllResources() {
        return repository.findAll();
    }

    public Resource getResourceById(Long id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Resource not found."));
    }

    public void addResource(String name, String category,
                            String location, int capacity) {

        if (name == null || name.isBlank()
                || category == null || category.isBlank()
                || location == null || location.isBlank()
                || capacity < 1) {
            throw new IllegalArgumentException("Invalid resource details.");
        }

        Resource resource = new Resource();
        resource.setName(name);
        resource.setCategory(category);
        resource.setLocation(location);
        resource.setCapacity(capacity);
        resource.setStatus(ResourceStatus.AVAILABLE);

        repository.save(resource);
    }

    public void updateResource(Long id, String name,
                               String category, String location,
                               int capacity, ResourceStatus status) {

        if (name == null || name.isBlank()
                || category == null || category.isBlank()
                || location == null || location.isBlank()
                || capacity < 1 || status == null) {
            throw new IllegalArgumentException("Invalid resource details.");
        }

        Resource resource = getResourceById(id);

        resource.setName(name);
        resource.setCategory(category);
        resource.setLocation(location);
        resource.setCapacity(capacity);
        resource.setStatus(status);

        repository.save(resource);
    }

    // Delete resource only if it has no booking history
    public void deleteResource(Long id) {

        getResourceById(id);

        if (bookingRepository.existsByResourceId(id)) {
            throw new IllegalArgumentException(
                    "Cannot delete resource because it has booking history.");
        }

        repository.deleteById(id);
    }
}