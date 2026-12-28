package com.medicare.hospital.config;

import com.medicare.hospital.entity.*;
import com.medicare.hospital.entity.enums.*;
import com.medicare.hospital.repository.*;
import com.medicare.hospital.service.AvailabilityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final NurseScheduleRepository nurseScheduleRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final HospitalAnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(AppProperties appProperties,
                           UserRepository userRepository,
                           DepartmentRepository departmentRepository,
                           StaffProfileRepository staffProfileRepository,
                           PatientProfileRepository patientProfileRepository,
                           DoctorScheduleRepository doctorScheduleRepository,
                           NurseScheduleRepository nurseScheduleRepository,
                           LeaveRequestRepository leaveRequestRepository,
                           HospitalAnnouncementRepository announcementRepository,
                           NotificationRepository notificationRepository,
                           AuditLogRepository auditLogRepository,
                           PasswordEncoder passwordEncoder) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.nurseScheduleRepository = nurseScheduleRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        User admin = ensureAdminAccount();

        if (!appProperties.getBootstrap().isSeedDemoData()) {
            log.info("Demo data seeding disabled (medicare.bootstrap.seed-demo-data=false).");
            return;
        }

        if (departmentRepository.count() == 0) {
            seedHospitalData(admin);
            log.info("MediCare - Hospital Connect demo dataset seeded successfully.");
        }
    }

    private User ensureAdminAccount() {
        String adminEmail = appProperties.getBootstrap().getAdminEmail().trim().toLowerCase();
        return userRepository.findByEmailIgnoreCase(adminEmail).orElseGet(() -> {
            String rawPassword = appProperties.getBootstrap().getAdminPassword();
            if (rawPassword == null || rawPassword.isBlank()) {
                log.warn("MEDICARE_ADMIN_PASSWORD not set; skipping automatic admin creation.");
                return null;
            }
            User admin = new User();
            admin.setEmail(adminEmail);
            admin.setPasswordHash(passwordEncoder.encode(rawPassword));
            admin.setRole(Role.ADMIN);
            admin.setFullName(appProperties.getBootstrap().getAdminName());
            admin.setPhone(appProperties.getBootstrap().getAdminPhone());
            admin.setActive(true);
            admin = userRepository.save(admin);

            AuditLog audit = new AuditLog();
            audit.setActorUser(admin);
            audit.setActorEmail(admin.getEmail());
            audit.setActorRole(Role.ADMIN.name());
            audit.setAction("SYSTEM_BOOTSTRAP_ADMIN");
            audit.setEntityType("USER");
            audit.setEntityId(admin.getId().toString());
            audit.setDetails("Initial hospital administrator account created during setup.");
            auditLogRepository.save(audit);

            log.info("Created initial ADMIN account: {}", adminEmail);
            return admin;
        });
    }

    private void seedHospitalData(User admin) {
        Department cardiology = createDept("Cardiology", "CARD",
                "Comprehensive heart and vascular care including diagnostics and interventional procedures.", "Block A - Floor 3");
        Department neurology = createDept("Neurology", "NEUR",
                "Specialized care for brain, spine, and nervous system disorders.", "Block A - Floor 4");
        Department orthopedics = createDept("Orthopedics", "ORTH",
                "Bone, joint, sports injury, and spine surgical and rehabilitation services.", "Block B - Floor 2");
        Department dermatology = createDept("Dermatology", "DERM",
                "Medical and clinical skin, hair, and nail care services.", "Block C - Floor 1");
        Department pediatrics = createDept("Pediatrics", "PEDI",
                "Dedicated healthcare for infants, children, and adolescents.", "Block B - Floor 3");
        Department generalMed = createDept("General Medicine", "GMED",
                "Primary care, internal medicine, and chronic disease management.", "Block A - Floor 1");
        Department gynecology = createDept("Gynecology", "GYNE",
                "Comprehensive women's health, obstetric, and gynecological services.", "Block B - Floor 4");
        Department ent = createDept("ENT", "ENT",
                "Ear, nose, throat, head, and neck medical and surgical care.", "Block C - Floor 2");

        // Doctors (including 2 in Cardiology so alternative doctor suggestion shines!)
        StaffProfile drArjun = createDoctor("Dr. Arjun Mehta", "arjun.mehta@medicarehospital.com", "+91 98401 11001",
                "Doctor@12345", "DOC-1001", cardiology, "Interventional Cardiologist", "MD, DM (Cardiology)",
                14, "TNMC-45891", "OPD-301",
                "Senior interventional cardiologist specializing in preventive cardiology, angioplasty, and heart failure management.",
                AdminAvailabilityStatus.AUTO);

        StaffProfile drPriya = createDoctor("Dr. Priya Nair", "priya.nair@medicarehospital.com", "+91 98401 11002",
                "Doctor@12345", "DOC-1002", cardiology, "Clinical Cardiologist", "MD, DNB (Cardiology)",
                10, "TNMC-51204", "OPD-304",
                "Specialist in echocardiography, arrhythmias, and non-invasive cardiac diagnostics.",
                AdminAvailabilityStatus.AVAILABLE);

        StaffProfile drVikram = createDoctor("Dr. Vikram Rao", "vikram.rao@medicarehospital.com", "+91 98401 11003",
                "Doctor@12345", "DOC-1003", neurology, "Senior Neurologist", "MD, DM (Neurology)",
                16, "TNMC-38920", "OPD-402",
                "Expert in stroke care, epilepsy management, and neuromuscular disorders.",
                AdminAvailabilityStatus.AVAILABLE);

        StaffProfile drKavya = createDoctor("Dr. Kavya Sundaram", "kavya.sundaram@medicarehospital.com", "+91 98401 11004",
                "Doctor@12345", "DOC-1004", orthopedics, "Orthopedic Surgeon", "MS (Ortho), Fellowship Joint Replacement",
                12, "TNMC-48712", "OPD-205",
                "Focused on sports injuries, arthroscopy, and minimally invasive knee and hip replacement.",
                AdminAvailabilityStatus.AUTO);

        StaffProfile drSneha = createDoctor("Dr. Sneha Kulkarni", "sneha.kulkarni@medicarehospital.com", "+91 98401 11005",
                "Doctor@12345", "DOC-1005", pediatrics, "Consultant Pediatrician", "MD (Pediatrics)",
                9, "TNMC-56311", "OPD-310",
                "Compassionate care for newborn wellness, immunizations, and childhood respiratory illnesses.",
                AdminAvailabilityStatus.AVAILABLE);

        StaffProfile drRohan = createDoctor("Dr. Rohan Verma", "rohan.verma@medicarehospital.com", "+91 98401 11006",
                "Doctor@12345", "DOC-1006", generalMed, "Internal Medicine Specialist", "MD (General Medicine)",
                11, "TNMC-49903", "OPD-102",
                "Dedicated to diabetes, hypertension, infectious disease management, and preventive health screenings.",
                AdminAvailabilityStatus.AUTO);

        StaffProfile drMeera = createDoctor("Dr. Meera Iyer", "meera.iyer@medicarehospital.com", "+91 98401 11007",
                "Doctor@12345", "DOC-1007", dermatology, "Consultant Dermatologist", "MD (Dermatology)",
                8, "TNMC-60122", "OPD-115",
                "Clinical dermatology specialist treating eczema, psoriasis, allergic conditions, and pediatric skin care.",
                AdminAvailabilityStatus.NOT_AVAILABLE);

        StaffProfile drDivya = createDoctor("Dr. Divya Menon", "divya.menon@medicarehospital.com", "+91 98401 11008",
                "Doctor@12345", "DOC-1008", gynecology, "Senior Gynecologist", "MS (OBG)",
                15, "TNMC-41209", "OPD-408",
                "Comprehensive obstetric care, high-risk pregnancy management, and minimally invasive gynecological procedures.",
                AdminAvailabilityStatus.AVAILABLE);

        StaffProfile drSanjay = createDoctor("Dr. Sanjay Gupta", "sanjay.gupta@medicarehospital.com", "+91 98401 11009",
                "Doctor@12345", "DOC-1009", ent, "ENT Specialist", "MS (ENT)",
                10, "TNMC-52988", "OPD-218",
                "Treating sinus disorders, hearing loss, voice problems, and sleep-related ENT conditions.",
                AdminAvailabilityStatus.AUTO);

        // Weekly Doctor Schedules
        List<DayOfWeek> weekdays = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        List<DayOfWeek> allDays = List.of(DayOfWeek.values());
        addDocSchedule(drArjun, allDays, LocalTime.of(9, 0), LocalTime.of(13, 0), "OPD-301");
        addDocSchedule(drArjun, weekdays, LocalTime.of(16, 0), LocalTime.of(19, 0), "OPD-301");
        addDocSchedule(drPriya, allDays, LocalTime.of(9, 30), LocalTime.of(21, 30), "OPD-304");
        addDocSchedule(drVikram, allDays, LocalTime.of(10, 0), LocalTime.of(20, 0), "OPD-402");
        addDocSchedule(drKavya, weekdays, LocalTime.of(9, 0), LocalTime.of(17, 0), "OPD-205");
        addDocSchedule(drSneha, allDays, LocalTime.of(9, 0), LocalTime.of(21, 0), "OPD-310");
        addDocSchedule(drRohan, allDays, LocalTime.of(8, 30), LocalTime.of(20, 30), "OPD-102");
        addDocSchedule(drMeera, weekdays, LocalTime.of(10, 0), LocalTime.of(16, 0), "OPD-115");
        addDocSchedule(drDivya, allDays, LocalTime.of(9, 0), LocalTime.of(21, 0), "OPD-408");
        addDocSchedule(drSanjay, weekdays, LocalTime.of(10, 0), LocalTime.of(18, 0), "OPD-218");

        // Nurses
        StaffProfile nrAnanya = createNurse("Ananya Iyer", "ananya.iyer@medicarehospital.com", "+91 98402 21001",
                "Nurse@12345", "NRS-2001", cardiology, "B.Sc Nursing, CCRN", 7, "TNNMC-88412",
                "Senior ICU cardiac care nurse leading telemetry and post-cath recovery rounds.");
        StaffProfile nrDeepak = createNurse("Deepak Sharma", "deepak.sharma@medicarehospital.com", "+91 98402 21002",
                "Nurse@12345", "NRS-2002", generalMed, "B.Sc Nursing", 5, "TNNMC-91205",
                "Experienced inpatient ward coordinator for General Medicine.");
        StaffProfile nrLakshmi = createNurse("Lakshmi Subramanian", "lakshmi.s@medicarehospital.com", "+91 98402 21003",
                "Nurse@12345", "NRS-2003", pediatrics, "M.Sc Pediatric Nursing", 9, "TNNMC-77451",
                "Lead nurse in the pediatric care and immunization wing.");

        // Nurse shift schedules
        addNurseSchedule(nrAnanya, allDays, ShiftName.MORNING, LocalTime.of(7, 0), LocalTime.of(15, 0), "Cardiac ICU - Ward A3");
        addNurseSchedule(nrDeepak, weekdays, ShiftName.EVENING, LocalTime.of(14, 0), LocalTime.of(22, 0), "General Ward - Block A1");
        addNurseSchedule(nrLakshmi, allDays, ShiftName.MORNING, LocalTime.of(8, 0), LocalTime.of(16, 0), "Pediatric Wing - Ward B3");

        // Patients
        User p1 = createPatient("Kiran Patel", "kiran.patel@example.com", "+91 98403 31001",
                "Patient@12345", Gender.MALE, LocalDate.of(1992, 5, 14),
                "42 Anna Nagar West, Chennai - 600040", "B+", "+91 98403 31099");
        createPatient("Aishwarya Reddy", "aishwarya.reddy@example.com", "+91 98403 31002",
                "Patient@12345", Gender.FEMALE, LocalDate.of(1996, 11, 28),
                "18 Adyar Main Road, Chennai - 600020", "O+", "+91 98403 31088");

        // Approved leave for Dr. Arjun Mehta TODAY so patients immediately see ON_LEAVE + Alternative Doctor (Dr. Priya Nair)
        LocalDate today = LocalDate.now(AvailabilityService.IST_ZONE);
        LeaveRequest approvedLeave = new LeaveRequest();
        approvedLeave.setStaff(drArjun);
        approvedLeave.setLeaveType(LeaveType.CONFERENCE);
        approvedLeave.setStartDate(today);
        approvedLeave.setEndDate(today.plusDays(2));
        approvedLeave.setReason("Attending National Interventional Cardiology Summit in Bengaluru.");
        approvedLeave.setStatus(LeaveStatus.APPROVED);
        approvedLeave.setAdminRemarks("Approved. Dr. Priya Nair is covering Cardiology OPD consultations.");
        approvedLeave.setReviewedBy(admin);
        approvedLeave.setReviewedAt(java.time.Instant.now());
        leaveRequestRepository.save(approvedLeave);

        // Pending leave request for Admin approval workflow
        LeaveRequest pendingLeave1 = new LeaveRequest();
        pendingLeave1.setStaff(drKavya);
        pendingLeave1.setLeaveType(LeaveType.CASUAL);
        pendingLeave1.setStartDate(today.plusDays(5));
        pendingLeave1.setEndDate(today.plusDays(6));
        pendingLeave1.setReason("Family commitment outside the city.");
        pendingLeave1.setStatus(LeaveStatus.PENDING);
        leaveRequestRepository.save(pendingLeave1);

        LeaveRequest pendingLeave2 = new LeaveRequest();
        pendingLeave2.setStaff(nrDeepak);
        pendingLeave2.setLeaveType(LeaveType.ANNUAL);
        pendingLeave2.setStartDate(today.plusDays(10));
        pendingLeave2.setEndDate(today.plusDays(13));
        pendingLeave2.setReason("Planned annual vacation with family.");
        pendingLeave2.setStatus(LeaveStatus.PENDING);
        leaveRequestRepository.save(pendingLeave2);

        // Announcements
        if (admin != null) {
            createAnnouncement("Updated Outpatient Consultation Timings",
                    "Morning OPD registration opens at 08:30 AM IST. Patients are advised to check live doctor availability before visiting.",
                    AnnouncementCategory.SCHEDULE, AnnouncementTargetRole.ALL, null, admin, today.plusMonths(2));
            createAnnouncement("Cardiology Coverage Notice",
                    "Dr. Arjun Mehta is attending the National Cardiology Summit. Dr. Priya Nair (OPD-304) is available for all Cardiology consultations.",
                    AnnouncementCategory.DEPARTMENT, AnnouncementTargetRole.PATIENT, cardiology, admin, today.plusDays(5));
            createAnnouncement("Annual Fire & Safety Drill",
                    "All doctors and nursing staff are requested to review updated emergency evacuation routes in Block A and B this Friday at 04:00 PM IST.",
                    AnnouncementCategory.EMERGENCY, AnnouncementTargetRole.ALL, null, admin, today.plusDays(14));

            Notification welcome = new Notification();
            welcome.setUser(p1);
            welcome.setTitle("Welcome to MediCare – Hospital Connect");
            welcome.setMessage("Browse departments and check real-time doctor availability updated in IST.");
            welcome.setType(NotificationType.SYSTEM);
            notificationRepository.save(welcome);
        }
    }

    private Department createDept(String name, String code, String desc, String floor) {
        Department d = new Department();
        d.setName(name);
        d.setCode(code);
        d.setDescription(desc);
        d.setFloorLocation(floor);
        d.setActive(true);
        return departmentRepository.save(d);
    }

    private StaffProfile createDoctor(String name, String email, String phone, String rawPass,
                                      String empCode, Department dept, String spec, String qual,
                                      int exp, String license, String room, String bio,
                                      AdminAvailabilityStatus status) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPhone(phone);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setRole(Role.DOCTOR);
        u.setActive(true);
        u = userRepository.save(u);

        StaffProfile sp = new StaffProfile();
        sp.setUser(u);
        sp.setEmployeeCode(empCode);
        sp.setStaffType(StaffType.DOCTOR);
        sp.setDepartment(dept);
        sp.setSpecialization(spec);
        sp.setQualification(qual);
        sp.setExperienceYears(exp);
        sp.setLicenseNumber(license);
        sp.setConsultationRoom(room);
        sp.setBio(bio);
        sp.setPublicDisplay(true);
        sp.setAdminAvailabilityStatus(status);
        return staffProfileRepository.save(sp);
    }

    private StaffProfile createNurse(String name, String email, String phone, String rawPass,
                                     String empCode, Department dept, String qual, int exp,
                                     String license, String bio) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPhone(phone);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setRole(Role.NURSE);
        u.setActive(true);
        u = userRepository.save(u);

        StaffProfile sp = new StaffProfile();
        sp.setUser(u);
        sp.setEmployeeCode(empCode);
        sp.setStaffType(StaffType.NURSE);
        sp.setDepartment(dept);
        sp.setSpecialization("Nursing Care");
        sp.setQualification(qual);
        sp.setExperienceYears(exp);
        sp.setLicenseNumber(license);
        sp.setBio(bio);
        sp.setPublicDisplay(false);
        return staffProfileRepository.save(sp);
    }

    private User createPatient(String name, String email, String phone, String rawPass,
                               Gender gender, LocalDate dob, String address, String bloodGroup, String emergency) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPhone(phone);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setRole(Role.PATIENT);
        u.setActive(true);
        u = userRepository.save(u);

        PatientProfile pp = new PatientProfile();
        pp.setUser(u);
        pp.setGender(gender);
        pp.setDateOfBirth(dob);
        pp.setAddress(address);
        pp.setBloodGroup(bloodGroup);
        pp.setEmergencyContact(emergency);
        patientProfileRepository.save(pp);
        return u;
    }

    private void addDocSchedule(StaffProfile doc, List<DayOfWeek> days, LocalTime start, LocalTime end, String room) {
        for (DayOfWeek day : days) {
            DoctorSchedule ds = new DoctorSchedule();
            ds.setStaff(doc);
            ds.setDayOfWeek(day);
            ds.setStartTime(start);
            ds.setEndTime(end);
            ds.setRoomNumber(room);
            ds.setActive(true);
            doctorScheduleRepository.save(ds);
        }
    }

    private void addNurseSchedule(StaffProfile nurse, List<DayOfWeek> days, ShiftName shift,
                                  LocalTime start, LocalTime end, String ward) {
        for (DayOfWeek day : days) {
            NurseSchedule ns = new NurseSchedule();
            ns.setStaff(nurse);
            ns.setDayOfWeek(day);
            ns.setShiftName(shift);
            ns.setStartTime(start);
            ns.setEndTime(end);
            ns.setWardName(ward);
            ns.setActive(true);
            nurseScheduleRepository.save(ns);
        }
    }

    private void createAnnouncement(String title, String msg, AnnouncementCategory cat,
                                    AnnouncementTargetRole target, Department dept, User creator, LocalDate expires) {
        HospitalAnnouncement a = new HospitalAnnouncement();
        a.setTitle(title);
        a.setMessage(msg);
        a.setCategory(cat);
        a.setTargetRole(target);
        a.setDepartment(dept);
        a.setCreatedBy(creator);
        a.setExpiresAt(expires);
        a.setActive(true);
        announcementRepository.save(a);
    }
}
