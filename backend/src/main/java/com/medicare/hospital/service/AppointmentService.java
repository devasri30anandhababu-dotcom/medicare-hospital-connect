package com.medicare.hospital.service;

import com.medicare.hospital.dto.AppointmentDtos;
import com.medicare.hospital.entity.Appointment;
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
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              UserRepository userRepository,
                              StaffProfileRepository staffProfileRepository,
                              LeaveRequestRepository leaveRequestRepository,
                              NotificationService notificationService,
                              AuditLogService auditLogService) {
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse bookAppointment(Long patientUserId,
                                                               AppointmentDtos.BookAppointmentRequest req,
                                                               HttpServletRequest httpReq) {
        LocalDate today = LocalDate.now(AvailabilityService.IST_ZONE);
        if (req.appointmentDate().isBefore(today)) {
            throw new BadRequestException("Appointment date cannot be in the past.");
        }

        User patient = userRepository.findById(patientUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient account not found."));
        StaffProfile doctor = staffProfileRepository.findByIdWithDetails(req.doctorId())
                .filter(s -> s.getStaffType() == StaffType.DOCTOR && s.getUser().isActive())
                .orElseThrow(() -> new ResourceNotFoundException("Selected doctor is not available."));

        if (!leaveRequestRepository.findApprovedLeavesOnDate(doctor.getId(), req.appointmentDate()).isEmpty()) {
            throw new ConflictException(doctor.getUser().getFullName() + " is on approved leave on " + req.appointmentDate() + ".");
        }

        if (appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatus(
                doctor.getId(), req.appointmentDate(), req.appointmentTime(), AppointmentStatus.BOOKED)) {
            throw new ConflictException("This consultation slot is already booked. Please choose another time.");
        }

        Appointment appt = new Appointment();
        appt.setPatient(patient);
        appt.setDoctor(doctor);
        appt.setAppointmentDate(req.appointmentDate());
        appt.setAppointmentTime(req.appointmentTime());
        appt.setReason(req.reason().trim());
        appt.setStatus(AppointmentStatus.BOOKED);
        appt = appointmentRepository.save(appt);

        notificationService.notifyUser(doctor.getUser(), "New Appointment Booked",
                patient.getFullName() + " booked a consultation on " + req.appointmentDate() + " at " + req.appointmentTime() + ".",
                NotificationType.SCHEDULE, appt.getId());

        auditLogService.log(patient, "APPOINTMENT_BOOKED", "APPOINTMENT", appt.getId().toString(),
                "Booked with " + doctor.getUser().getFullName() + " on " + req.appointmentDate(), httpReq);

        return toResponse(appt);
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.AppointmentResponse> getMyPatientAppointments(Long patientUserId) {
        return appointmentRepository.findByPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(patientUserId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.AppointmentResponse> getMyDoctorAppointments(Long doctorUserId) {
        StaffProfile doctor = staffProfileRepository.findByUserId(doctorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found."));
        return appointmentRepository.findByDoctorIdOrderByAppointmentDateAscAppointmentTimeAsc(doctor.getId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse cancelAppointment(Long appointmentId, Long currentUserId,
                                                                 HttpServletRequest httpReq) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
        boolean isPatient = appt.getPatient().getId().equals(currentUserId);
        boolean isDoctor = appt.getDoctor().getUser().getId().equals(currentUserId);
        if (!isPatient && !isDoctor) {
            throw new ForbiddenException("You do not have permission to cancel this appointment.");
        }
        if (appt.getStatus() != AppointmentStatus.BOOKED) {
            throw new BadRequestException("Only booked appointments can be cancelled.");
        }
        appt.setStatus(AppointmentStatus.CANCELLED);
        appt = appointmentRepository.save(appt);

        User actor = userRepository.findById(currentUserId).orElse(null);
        auditLogService.log(actor, "APPOINTMENT_CANCELLED", "APPOINTMENT", appt.getId().toString(),
                "Appointment cancelled", httpReq);
        return toResponse(appt);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse completeAppointment(Long appointmentId, Long doctorUserId,
                                                                   String notes, HttpServletRequest httpReq) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));
        if (!appt.getDoctor().getUser().getId().equals(doctorUserId)) {
            throw new ForbiddenException("Only the assigned doctor can complete this appointment.");
        }
        if (appt.getStatus() != AppointmentStatus.BOOKED) {
            throw new BadRequestException("Only booked appointments can be marked as completed.");
        }
        appt.setStatus(AppointmentStatus.COMPLETED);
        appt.setDoctorNotes(notes != null && !notes.isBlank() ? notes.trim() : null);
        appt = appointmentRepository.save(appt);

        notificationService.notifyUser(appt.getPatient(), "Consultation Completed",
                "Your appointment with " + appt.getDoctor().getUser().getFullName() + " on " + appt.getAppointmentDate() + " is marked completed.",
                NotificationType.SCHEDULE, appt.getId());

        auditLogService.log(appt.getDoctor().getUser(), "APPOINTMENT_COMPLETED", "APPOINTMENT", appt.getId().toString(),
                "Completed appointment for " + appt.getPatient().getFullName(), httpReq);
        return toResponse(appt);
    }

    private AppointmentDtos.AppointmentResponse toResponse(Appointment a) {
        return new AppointmentDtos.AppointmentResponse(
                a.getId(),
                a.getPatient().getId(),
                a.getPatient().getFullName(),
                a.getDoctor().getId(),
                a.getDoctor().getUser().getFullName(),
                a.getDoctor().getDepartment().getName(),
                a.getDoctor().getConsultationRoom(),
                a.getAppointmentDate(),
                a.getAppointmentTime(),
                a.getReason(),
                a.getStatus(),
                a.getDoctorNotes(),
                a.getCreatedAt()
        );
    }
}
