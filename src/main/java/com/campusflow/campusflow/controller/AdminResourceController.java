package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.entity.Resource;
import com.campusflow.campusflow.enums.ResourceStatus;
import com.campusflow.campusflow.service.ResourceService;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/resources")
public class AdminResourceController {

    private final ResourceService resourceService;

    public AdminResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    private boolean isAdmin(HttpSession session) {
        return session.getAttribute("loggedInUser") != null
                && "ADMIN".equals(session.getAttribute("userRole"));
    }

    @GetMapping
    public String listResources(HttpSession session, Model model) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        model.addAttribute("resources",
                resourceService.getAllResources());

        return "admin-resources";
    }

    @GetMapping("/new")
    public String newResourceForm(HttpSession session, Model model) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        model.addAttribute("resource", new Resource());
        model.addAttribute("statuses", ResourceStatus.values());

        return "resource-form";
    }

    @PostMapping("/new")
    public String addResource(
            @RequestParam String name,
            @RequestParam String category,
            @RequestParam String location,
            @RequestParam int capacity,
            HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        try {
            resourceService.addResource(
                    name, category, location, capacity);
        } catch (IllegalArgumentException e) {
            return "redirect:/admin/resources/new?error";
        }

        return "redirect:/admin/resources?success=added";
    }

    @GetMapping("/edit/{id}")
    public String editResourceForm(
            @PathVariable Long id,
            HttpSession session,
            Model model) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        try {
            model.addAttribute("resource",
                    resourceService.getResourceById(id));
            model.addAttribute("statuses", ResourceStatus.values());
        } catch (IllegalArgumentException e) {
            return "redirect:/admin/resources?error=notfound";
        }

        return "resource-form";
    }

    @PostMapping("/edit/{id}")
    public String updateResource(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam String category,
            @RequestParam String location,
            @RequestParam int capacity,
            @RequestParam ResourceStatus status,
            HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        try {
            resourceService.updateResource(
                    id, name, category, location, capacity, status);
        } catch (IllegalArgumentException e) {
            return "redirect:/admin/resources?error=update";
        }

        return "redirect:/admin/resources?success=updated";
    }

    @PostMapping("/delete/{id}")
    public String deleteResource(
            @PathVariable Long id,
            HttpSession session) {

        if (!isAdmin(session)) {
            return "redirect:/";
        }

        try {
            resourceService.deleteResource(id);
            return "redirect:/admin/resources?success=deleted";

        } catch (IllegalArgumentException e) {
            return "redirect:/admin/resources?error=delete";
        }
    }
}