package com.medicare.hospital.entity;

import com.medicare.hospital.entity.enums.AdminAvailabilityStatus;
import com.medicare.hospital.entity.enums.StaffType;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "staff_profiles", indexes = {
    @Index(name = "idx_staff_type", columnList = "staff_type"),
    @Index(name = "idx_staff_department", columnList = "department_id"),
    @Index(name = "idx_staff_specialization", columnList = "specialization")
})
public class StaffProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "employee_code", nullable = false, unique = true, length = 30)
    private String employeeCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "staff_type", nullable = false, length = 20)
    private StaffType staffType;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(length = 120)
    private String specialization;

    @Column(length = 150)
    private String qualification;

    @Column(name = "experience_years", nullable = false)
    private int experienceYears = 0;

    @Column(name = "license_number", length = 60)
    private String licenseNumber;

    @Column(name = "consultation_room", length = 40)
    private String consultationRoom;

    @Column(length = 800)
    private String bio;

    @Enumerated(EnumType.STRING)
    @Column(name = "admin_availability_status", nullable = false, length = 20)
    private AdminAvailabilityStatus adminAvailabilityStatus = AdminAvailabilityStatus.AUTO;

    @Column(name = "public_display", nullable = false)
    private boolean publicDisplay = true;

    @Column(name = "profile_updated_at", nullable = false)
    private Instant profileUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.profileUpdatedAt == null) {
            this.profileUpdatedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        Instant now = Instant.now();
        this.updatedAt = now;
        this.profileUpdatedAt = now;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }

    public StaffType getStaffType() { return staffType; }
    public void setStaffType(StaffType staffType) { this.staffType = staffType; }

    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }

    public String getSpecialization() { return specialization; }
    public void setSpecialization(String specialization) { this.specialization = specialization; }

    public String getQualification() { return qualification; }
    public void setQualification(String qualification) { this.qualification = qualification; }

    public int getExperienceYears() { return experienceYears; }
    public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getConsultationRoom() { return consultationRoom; }
    public void setConsultationRoom(String consultationRoom) { this.consultationRoom = consultationRoom; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public AdminAvailabilityStatus getAdminAvailabilityStatus() { return adminAvailabilityStatus; }
    public void setAdminAvailabilityStatus(AdminAvailabilityStatus adminAvailabilityStatus) {
        this.adminAvailabilityStatus = adminAvailabilityStatus;
        this.profileUpdatedAt = Instant.now();
    }

    public boolean isPublicDisplay() { return publicDisplay; }
    public void setPublicDisplay(boolean publicDisplay) { this.publicDisplay = publicDisplay; }

    public Instant getProfileUpdatedAt() { return profileUpdatedAt; }
    public void setProfileUpdatedAt(Instant profileUpdatedAt) { this.profileUpdatedAt = profileUpdatedAt; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
