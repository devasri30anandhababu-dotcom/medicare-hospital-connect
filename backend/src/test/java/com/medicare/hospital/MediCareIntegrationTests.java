package com.medicare.hospital;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.Gender;
import com.medicare.hospital.entity.enums.LeaveType;
import com.medicare.hospital.repository.UserRepository;
import com.medicare.hospital.service.AvailabilityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MediCareIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void testPatientRegistrationUsesBcryptAndEnforcesUniqueEmail() throws Exception {
        String email = "test.patient." + System.currentTimeMillis() + "@example.com";
        Map<String, Object> payload = Map.of(
                "fullName", "Test Patient",
                "email", email,
                "phone", "+91 9876543210",
                "password", "SecurePass@123",
                "confirmPassword", "SecurePass@123",
                "gender", Gender.FEMALE.name(),
                "dateOfBirth", "1995-03-10",
                "address", "123 Healthcare Avenue, Chennai"
        );

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        User saved = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("SecurePass@123");
        assertThat(passwordEncoder.matches("SecurePass@123", saved.getPasswordHash())).isTrue();

        // Duplicate email must fail with 409
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isConflict());
    }

    @Test
    void testUnauthorizedAndRoleBasedAccessControl() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/doctors/me/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/nurses/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/patients/dashboard")).andExpect(status().isUnauthorized());

        MockHttpSession patientSession = loginAs("kiran.patel@example.com", "Patient@12345");
        mockMvc.perform(get("/api/patients/dashboard").session(patientSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/dashboard").session(patientSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/doctors/me/dashboard").session(patientSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/nurses/dashboard").session(patientSession)).andExpect(status().isForbidden());

        MockHttpSession doctorSession = loginAs("priya.nair@medicarehospital.com", "Doctor@12345");
        mockMvc.perform(get("/api/doctors/me/dashboard").session(doctorSession)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/dashboard").session(doctorSession)).andExpect(status().isForbidden());
        mockMvc.perform(put("/api/admin/leave-requests/1/approve").with(csrf()).session(doctorSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void testPublicDoctorDirectoryShowsLeaveAndAlternativesWithoutLeakingPrivateFields() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/doctors"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode doctors = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(doctors.size()).isGreaterThanOrEqualTo(5);

        JsonNode arjun = null;
        for (JsonNode d : doctors) {
            // Never expose private credentials or contact fields to public
            assertThat(d.has("email")).isFalse();
            assertThat(d.has("phone")).isFalse();
            assertThat(d.has("passwordHash")).isFalse();
            assertThat(d.has("employeeCode")).isFalse();
            if (d.get("fullName").asText().contains("Arjun Mehta")) {
                arjun = d;
            }
        }
        assertThat(arjun).isNotNull();
        assertThat(arjun.get("availabilityStatus").asText()).isEqualTo("ON_LEAVE");
        assertThat(arjun.get("alternativeDoctors").size()).isGreaterThanOrEqualTo(1);
        assertThat(arjun.get("alternativeDoctors").get(0).get("fullName").asText()).contains("Priya Nair");
    }

    @Test
    void testLeaveApplicationApprovalAndOverlapPrevention() throws Exception {
        MockHttpSession doctorSession = loginAs("vikram.rao@medicarehospital.com", "Doctor@12345");
        MockHttpSession adminSession = loginAs("admin.medicenter@gmail.com", "admin@12345");

        LocalDate start = LocalDate.now(AvailabilityService.IST_ZONE).plusDays(20);
        LocalDate end = start.plusDays(2);

        Map<String, Object> leavePayload = Map.of(
                "leaveType", LeaveType.CASUAL.name(),
                "startDate", start.toString(),
                "endDate", end.toString(),
                "reason", "Integration test leave request."
        );

        MvcResult created = mockMvc.perform(post("/api/doctors/leave-requests")
                        .with(csrf())
                        .session(doctorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(leavePayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        long leaveId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Admin approves the leave
        mockMvc.perform(put("/api/admin/leave-requests/" + leaveId + "/approve")
                        .with(csrf())
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("adminRemarks", "Approved for testing"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Overlapping leave request must be rejected with 409 Conflict
        mockMvc.perform(post("/api/doctors/leave-requests")
                        .with(csrf())
                        .session(doctorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(leavePayload)))
                .andExpect(status().isConflict());
    }
}
