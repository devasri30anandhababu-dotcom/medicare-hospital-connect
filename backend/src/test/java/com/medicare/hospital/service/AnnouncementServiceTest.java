package com.medicare.hospital.service;

import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.entity.HospitalAnnouncement;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.AnnouncementCategory;
import com.medicare.hospital.entity.enums.AnnouncementTargetRole;
import com.medicare.hospital.entity.enums.NotificationType;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.DepartmentRepository;
import com.medicare.hospital.repository.HospitalAnnouncementRepository;
import com.medicare.hospital.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnnouncementServiceTest {

    @Mock
    private HospitalAnnouncementRepository announcementRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AnnouncementService announcementService;

    @Test
    void broadcastsToAllNonAdminRolesWhenTargetIsAll() {
        User admin = new User();
        admin.setId(1L);
        admin.setFullName("Admin User");
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(announcementRepository.save(any(HospitalAnnouncement.class))).thenAnswer(inv -> {
            HospitalAnnouncement a = inv.getArgument(0);
            a.setId(15L);
            return a;
        });

        String longMessage = "A".repeat(200);
        var req = new CommonDtos.AnnouncementRequest(
                "Holiday Notice", longMessage, AnnouncementCategory.HOLIDAY,
                AnnouncementTargetRole.ALL, null, LocalDate.now().plusDays(7), true);

        var res = announcementService.createAnnouncement(req, 1L, null);

        assertThat(res.id()).isEqualTo(15L);
        String expectedMsg = "A".repeat(140) + "...";
        verify(notificationService).notifyRole(Role.DOCTOR, "Announcement: Holiday Notice",
                expectedMsg, NotificationType.ANNOUNCEMENT, 15L);
        verify(notificationService).notifyRole(Role.NURSE, "Announcement: Holiday Notice",
                expectedMsg, NotificationType.ANNOUNCEMENT, 15L);
        verify(notificationService).notifyRole(Role.PATIENT, "Announcement: Holiday Notice",
                expectedMsg, NotificationType.ANNOUNCEMENT, 15L);
    }

    @Test
    void notifiesOnlyTargetedRoleWhenSpecificAudienceChosen() {
        User admin = new User();
        admin.setId(1L);
        admin.setFullName("Admin User");
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(announcementRepository.save(any(HospitalAnnouncement.class))).thenAnswer(inv -> {
            HospitalAnnouncement a = inv.getArgument(0);
            a.setId(22L);
            return a;
        });

        var req = new CommonDtos.AnnouncementRequest(
                "Shift Update", "Please review weekend roster.", AnnouncementCategory.SCHEDULE,
                AnnouncementTargetRole.NURSE, null, null, null);

        announcementService.createAnnouncement(req, 1L, null);

        verify(notificationService).notifyRole(eq(Role.NURSE), eq("Announcement: Shift Update"),
                eq("Please review weekend roster."), eq(NotificationType.ANNOUNCEMENT), eq(22L));
        verify(notificationService, never()).notifyRole(eq(Role.DOCTOR), any(), any(), any(), any());
        verify(notificationService, never()).notifyRole(eq(Role.PATIENT), any(), any(), any(), any());
    }

    @Test
    void softDeactivatesAnnouncementOnDelete() {
        HospitalAnnouncement a = new HospitalAnnouncement();
        a.setId(9L);
        a.setTitle("Old Notice");
        a.setActive(true);
        User admin = new User();
        admin.setId(1L);

        when(announcementRepository.findById(9L)).thenReturn(Optional.of(a));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        announcementService.deleteAnnouncement(9L, 1L, null);

        assertThat(a.isActive()).isFalse();
        verify(announcementRepository).save(a);
        verify(auditLogService).log(eq(admin), eq("ANNOUNCEMENT_DEACTIVATED"), eq("ANNOUNCEMENT"),
                eq("9"), any(), eq(null));
    }

    @Test
    void throwsNotFoundWhenDepartmentDoesNotExist() {
        User admin = new User();
        admin.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

        var req = new CommonDtos.AnnouncementRequest(
                "Dept Notice", "Updated OPD timings.", AnnouncementCategory.DEPARTMENT,
                AnnouncementTargetRole.DOCTOR, 99L, null, true);

        assertThatThrownBy(() -> announcementService.createAnnouncement(req, 1L, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Department");
    }

    @Test
    void throwsNotFoundWhenDeletingMissingAnnouncement() {
        when(announcementRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> announcementService.deleteAnnouncement(404L, 1L, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
