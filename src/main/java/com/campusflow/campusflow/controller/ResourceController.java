package com.campusflow.campusflow.controller;

import com.campusflow.campusflow.service.ResourceService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ResourceController {

    private final ResourceService service;

    public ResourceController(ResourceService service) {
        this.service = service;
    }

    @GetMapping("/resources")
    public String showResources(Model model) {
        model.addAttribute("resources", service.getAllResources());
        return "resources";
    }
}