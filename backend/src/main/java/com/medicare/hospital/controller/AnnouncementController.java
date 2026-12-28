package com.medicare.hospital.controller;

import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.security.SecurityUtils;
import com.medicare.hospital.service.AnnouncementService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping("/public")
    public List<CommonDtos.AnnouncementResponse> getPublic() {
        return announcementService.getPublicAnnouncements();
    }

    @GetMapping
    public List<CommonDtos.AnnouncementResponse> getForCurrentUser() {
        return announcementService.getForRole(SecurityUtils.getCurrentUserDetails().getRole());
    }
}
