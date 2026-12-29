package com.medicare.hospital.service;

import com.medicare.hospital.entity.Notification;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.NotificationType;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.NotificationRepository;
import com.medicare.hospital.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void ignoresNullUserInNotifyUser() {
        notificationService.notifyUser(null, "Title", "Message", NotificationType.SYSTEM, 1L);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void notifiesAllActiveUsersWithRole() {
        User u1 = new User();
        u1.setId(1L);
        User u2 = new User();
        u2.setId(2L);
        when(userRepository.findByRoleAndActiveTrue(Role.ADMIN)).thenReturn(List.of(u1, u2));

        notificationService.notifyRole(Role.ADMIN, "Leave Request", "New leave submitted", NotificationType.LEAVE, 42L);

        verify(notificationRepository, times(2)).save(any(Notification.class));
    }

    @Test
    void returnsUnreadCountForUser() {
        when(notificationRepository.countByUserIdAndReadFalse(7L)).thenReturn(3L);
        assertThat(notificationService.getUnreadCount(7L)).isEqualTo(3L);
    }

    @Test
    void throwsNotFoundWhenMarkingMissingNotificationAsRead() {
        when(notificationRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.markAsRead(404L, 10L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void rejectsMarkingAnotherUsersNotificationAsRead() {
        User owner = new User();
        owner.setId(10L);
        Notification n = new Notification();
        n.setId(5L);
        n.setUser(owner);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(n));

        assertThatThrownBy(() -> notificationService.markAsRead(5L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void marksOwnedNotificationAsRead() {
        User owner = new User();
        owner.setId(10L);
        Notification n = new Notification();
        n.setId(5L);
        n.setUser(owner);
        n.setRead(false);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(n));

        notificationService.markAsRead(5L, 10L);

        assertThat(n.isRead()).isTrue();
        verify(notificationRepository).save(n);
    }

    @Test
    void marksAllUnreadNotificationsAsRead() {
        Notification n1 = new Notification();
        n1.setRead(false);
        Notification n2 = new Notification();
        n2.setRead(true);
        when(notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(10L))
                .thenReturn(List.of(n1, n2));

        notificationService.markAllAsRead(10L);

        assertThat(n1.isRead()).isTrue();
        assertThat(n2.isRead()).isTrue();
        verify(notificationRepository).saveAll(List.of(n1, n2));
    }
}
