package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.AdminDtos.StoreSettingsResponse;
import com.glowbeauty.backend.service.AdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings")
public class StoreSettingsController {

    private final AdminService adminService;

    public StoreSettingsController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/public")
    public StoreSettingsResponse getPublicSettings() {
        return adminService.getStoreSettings();
    }
}
