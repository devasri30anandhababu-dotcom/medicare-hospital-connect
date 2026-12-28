package com.medicare.hospital.service;

import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.entity.Notification;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.NotificationType;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.NotificationRepository;
import com.medicare.hospital.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void notifyUser(User user, String title, String message, NotificationType type, Long referenceId) {
        if (user == null) return;
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setReferenceId(referenceId);
        notificationRepository.save(n);
    }

    @Transactional
    public void notifyRole(Role role, String title, String message, NotificationType type, Long referenceId) {
        List<User> recipients = userRepository.findByRoleAndActiveTrue(role);
        for (User u : recipients) {
            notifyUser(u, title, message, type, referenceId);
        }
    }

    @Transactional(readOnly = true)
    public List<CommonDtos.NotificationResponse> getMyNotifications(Long userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(n -> new CommonDtos.NotificationResponse(
                        n.getId(), n.getTitle(), n.getMessage(),
                        n.getType(), n.isRead(), n.getReferenceId(), n.getCreatedAt()
                )).toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!n.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Notification not found.");
        }
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> list = notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : list) {
            if (!n.isRead()) {
                n.setRead(true);
            }
        }
        notificationRepository.saveAll(list);
    }
}
