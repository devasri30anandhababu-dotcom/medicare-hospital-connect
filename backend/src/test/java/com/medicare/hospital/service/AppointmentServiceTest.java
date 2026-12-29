package com.medicare.hospital.service;

import com.medicare.hospital.dto.AppointmentDtos;
import com.medicare.hospital.entity.Appointment;
import com.medicare.hospital.entity.Department;
import com.medicare.hospital.entity.LeaveRequest;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.AppointmentStatus;
import com.medicare.hospital.entity.enums.NotificationType;
import com.medicare.hospital.entity.enums.StaffType;
import com.medicare.hospital.exception.BadRequestException;
import com.medicare.hospital.exception.ConflictException;
import com.medicare.hospital.exception.ForbiddenException;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.AppointmentRepository;
import com.medicare.hospital.repository.LeaveRequestRepository;
import com.medicare.hospital.repository.StaffProfileRepository;
import com.medicare.hospital.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private StaffProfileRepository staffProfileRepository;
    @Mock
    private LeaveRequestRepository leaveRequestRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AppointmentService appointmentService;

    private User patient;
    private User doctorUser;
    private StaffProfile doctor;
    private LocalDate tomorrow;
    private LocalTime tenAm;

    @BeforeEach
    void setUp() {
        patient = new User();
        patient.setId(1L);
        patient.setFullName("Kiran Patel");
        patient.setActive(true);

        doctorUser = new User();
        doctorUser.setId(2L);
        doctorUser.setFullName("Dr. Priya Nair");
        doctorUser.setActive(true);

        Department dept = new Department();
        dept.setId(10L);
        dept.setName("Cardiology");
        dept.setActive(true);

        doctor = new StaffProfile();
        doctor.setId(20L);
        doctor.setUser(doctorUser);
        doctor.setDepartment(dept);
        doctor.setStaffType(StaffType.DOCTOR);
        doctor.setConsultationRoom("C-204");

        tomorrow = LocalDate.now(AvailabilityService.IST_ZONE).plusDays(1);
        tenAm = LocalTime.of(10, 0);
    }

    @Test
    void rejectsAppointmentInThePast() {
        LocalDate yesterday = LocalDate.now(AvailabilityService.IST_ZONE).minusDays(1);
        var req = new AppointmentDtos.BookAppointmentRequest(20L, yesterday, tenAm, "Routine checkup");

        assertThatThrownBy(() -> appointmentService.bookAppointment(1L, req, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("past");
    }

    @Test
    void rejectsBookingWhenPatientNotFound() {
        var req = new AppointmentDtos.BookAppointmentRequest(20L, tomorrow, tenAm, "Routine checkup");
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.bookAppointment(99L, req, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Patient");
    }

    @Test
    void rejectsBookingWhenDoctorOnApprovedLeave() {
        var req = new AppointmentDtos.BookAppointmentRequest(20L, tomorrow, tenAm, "Chest consultation");
        when(userRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(staffProfileRepository.findByIdWithDetails(20L)).thenReturn(Optional.of(doctor));
        when(leaveRequestRepository.findApprovedLeavesOnDate(20L, tomorrow))
                .thenReturn(List.of(new LeaveRequest()));

        assertThatThrownBy(() -> appointmentService.bookAppointment(1L, req, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("approved leave");
    }

    @Test
    void rejectsDoubleBookingSameSlot() {
        var req = new AppointmentDtos.BookAppointmentRequest(20L, tomorrow, tenAm, "Follow-up visit");
        when(userRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(staffProfileRepository.findByIdWithDetails(20L)).thenReturn(Optional.of(doctor));
        when(leaveRequestRepository.findApprovedLeavesOnDate(20L, tomorrow)).thenReturn(List.of());
        when(appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatus(
                20L, tomorrow, tenAm, AppointmentStatus.BOOKED)).thenReturn(true);

        assertThatThrownBy(() -> appointmentService.bookAppointment(1L, req, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already booked");
    }

    @Test
    void booksAppointmentSuccessfullyAndNotifiesDoctor() {
        var req = new AppointmentDtos.BookAppointmentRequest(20L, tomorrow, tenAm, "  Heart checkup  ");
        when(userRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(staffProfileRepository.findByIdWithDetails(20L)).thenReturn(Optional.of(doctor));
        when(leaveRequestRepository.findApprovedLeavesOnDate(20L, tomorrow)).thenReturn(List.of());
        when(appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatus(
                20L, tomorrow, tenAm, AppointmentStatus.BOOKED)).thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            a.setId(50L);
            return a;
        });

        var res = appointmentService.bookAppointment(1L, req, null);

        assertThat(res.id()).isEqualTo(50L);
        assertThat(res.status()).isEqualTo(AppointmentStatus.BOOKED);
        assertThat(res.reason()).isEqualTo("Heart checkup");
        verify(notificationService).notifyUser(eq(doctorUser), eq("New Appointment Booked"),
                contains("Kiran Patel"), eq(NotificationType.SCHEDULE), eq(50L));
        verify(auditLogService).log(eq(patient), eq("APPOINTMENT_BOOKED"), eq("APPOINTMENT"),
                eq("50"), contains("Dr. Priya Nair"), eq(null));
    }

    @Test
    void preventsUnauthorizedUserFromCancellingAppointment() {
        Appointment appt = new Appointment();
        appt.setId(50L);
        appt.setPatient(patient);
        appt.setDoctor(doctor);
        appt.setStatus(AppointmentStatus.BOOKED);
        when(appointmentRepository.findById(50L)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.cancelAppointment(50L, 999L, null))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void preventsCancellingNonBookedAppointment() {
        Appointment appt = new Appointment();
        appt.setId(50L);
        appt.setPatient(patient);
        appt.setDoctor(doctor);
        appt.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById(50L)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.cancelAppointment(50L, 1L, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Only booked");
    }

    @Test
    void allowsAssignedDoctorToCompleteAppointment() {
        Appointment appt = new Appointment();
        appt.setId(50L);
        appt.setPatient(patient);
        appt.setDoctor(doctor);
        appt.setAppointmentDate(tomorrow);
        appt.setAppointmentTime(tenAm);
        appt.setStatus(AppointmentStatus.BOOKED);
        when(appointmentRepository.findById(50L)).thenReturn(Optional.of(appt));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        var res = appointmentService.completeAppointment(50L, 2L, "  Vitals normal  ", null);

        assertThat(res.status()).isEqualTo(AppointmentStatus.COMPLETED);
        assertThat(res.doctorNotes()).isEqualTo("Vitals normal");
        verify(notificationService).notifyUser(eq(patient), eq("Consultation Completed"),
                contains("Dr. Priya Nair"), eq(NotificationType.SCHEDULE), eq(50L));
    }

    @Test
    void rejectsBookingWhenDoctorNotFound() {
        var req = new AppointmentDtos.BookAppointmentRequest(999L, tomorrow, tenAm, "General checkup");
        when(userRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(staffProfileRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> appointmentService.bookAppointment(1L, req, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("doctor");
    }

    @Test
    void allowsPatientToCancelBookedAppointment() {
        Appointment appt = new Appointment();
        appt.setId(50L);
        appt.setPatient(patient);
        appt.setDoctor(doctor);
        appt.setStatus(AppointmentStatus.BOOKED);
        when(appointmentRepository.findById(50L)).thenReturn(Optional.of(appt));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById(1L)).thenReturn(Optional.of(patient));

        var res = appointmentService.cancelAppointment(50L, 1L, null);

        assertThat(res.status()).isEqualTo(AppointmentStatus.CANCELLED);
        verify(auditLogService).log(eq(patient), eq("APPOINTMENT_CANCELLED"), eq("APPOINTMENT"),
                eq("50"), any(), eq(null));
    }

    @Test
    void preventsNonAssignedDoctorFromCompletingAppointment() {
        Appointment appt = new Appointment();
        appt.setId(50L);
        appt.setPatient(patient);
        appt.setDoctor(doctor);
        appt.setStatus(AppointmentStatus.BOOKED);
        when(appointmentRepository.findById(50L)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> appointmentService.completeAppointment(50L, 777L, "Done", null))
                .isInstanceOf(ForbiddenException.class);
    }
}
