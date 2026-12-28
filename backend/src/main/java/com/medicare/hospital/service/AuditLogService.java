package com.medicare.hospital.service;

import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.entity.AuditLog;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.repository.AuditLogRepository;
import com.medicare.hospital.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void log(Long actorUserId, String actorEmail, String actorRole,
                    String action, String entityType, String entityId,
                    String details, HttpServletRequest request) {
        AuditLog log = new AuditLog();
        if (actorUserId != null) {
            userRepository.findById(actorUserId).ifPresent(log::setActorUser);
        }
        log.setActorEmail(actorEmail);
        log.setActorRole(actorRole);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details != null && details.length() > 990 ? details.substring(0, 990) : details);
        log.setIpAddress(extractIp(request));
        auditLogRepository.save(log);
    }

    @Transactional
    public void log(User actor, String action, String entityType, String entityId,
                    String details, HttpServletRequest request) {
        log(actor != null ? actor.getId() : null,
            actor != null ? actor.getEmail() : "system",
            actor != null ? actor.getRole().name() : "SYSTEM",
            action, entityType, entityId, details, request);
    }

    @Transactional(readOnly = true)
    public List<CommonDtos.AuditLogResponse> getRecentLogs() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(l -> new CommonDtos.AuditLogResponse(
                        l.getId(),
                        l.getActorEmail(),
                        l.getActorRole(),
                        l.getAction(),
                        l.getEntityType(),
                        l.getEntityId(),
                        l.getDetails(),
                        l.getIpAddress(),
                        l.getCreatedAt()
                )).toList();
    }

    private String extractIp(HttpServletRequest request) {
        if (request == null) return null;
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
