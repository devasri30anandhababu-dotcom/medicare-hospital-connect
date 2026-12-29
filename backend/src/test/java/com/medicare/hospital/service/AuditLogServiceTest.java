package com.medicare.hospital.service;

import com.medicare.hospital.entity.AuditLog;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.repository.AuditLogRepository;
import com.medicare.hospital.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    void extractsFirstIpFromXForwardedForHeader() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("X-Forwarded-For", "203.0.113.10, 10.0.0.1");
        req.setRemoteAddr("127.0.0.1");

        User actor = new User();
        actor.setId(5L);
        actor.setEmail("admin@medicare.local");
        actor.setRole(Role.ADMIN);
        when(userRepository.findById(5L)).thenReturn(Optional.of(actor));

        auditLogService.log(actor, "TEST_ACTION", "ENTITY", "1", "Details", req);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertThat(captor.getValue().getIpAddress()).isEqualTo("203.0.113.10");
        assertThat(captor.getValue().getActorEmail()).isEqualTo("admin@medicare.local");
        assertThat(captor.getValue().getActorRole()).isEqualTo("ADMIN");
    }

    @Test
    void fallsBackToRemoteAddrWhenForwardedHeaderMissing() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("192.168.1.44");

        auditLogService.log(null, "SYSTEM_TASK", "JOB", "99", "Ran cleanup", req);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertThat(captor.getValue().getIpAddress()).isEqualTo("192.168.1.44");
        assertThat(captor.getValue().getActorEmail()).isEqualTo("system");
        assertThat(captor.getValue().getActorRole()).isEqualTo("SYSTEM");
    }

    @Test
    void ignoresBlankForwardedHeaderAndUsesRemoteAddr() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("X-Forwarded-For", "   ");
        req.setRemoteAddr("10.10.0.5");

        auditLogService.log(null, "HEALTH_CHECK", "SYSTEM", "0", "OK", req);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertThat(captor.getValue().getIpAddress()).isEqualTo("10.10.0.5");
    }

    @Test
    void truncatesDetailsExceedingLimit() {
        String longDetails = "x".repeat(1200);

        auditLogService.log(null, "BULK_ACTION", "ENTITY", "1", longDetails, null);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertThat(captor.getValue().getDetails()).hasSize(990);
        assertThat(captor.getValue().getIpAddress()).isNull();
    }
}
