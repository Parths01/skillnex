package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "schools")
public class School {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String address;

    @Column(unique = true)
    private String email;

    private String phone;

    @Column(name = "logo_url")
    private String logoUrl;

    @Column(name = "admin_id")
    private Long adminId;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public School() {}

    public School(Long id, String name, String address, String email, String phone, String logoUrl, Long adminId, Boolean isActive, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.email = email;
        this.phone = phone;
        this.logoUrl = logoUrl;
        this.adminId = adminId;
        this.isActive = isActive != null ? isActive : true;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static SchoolBuilder builder() {
        return new SchoolBuilder();
    }

    public static class SchoolBuilder {
        private Long id;
        private String name;
        private String address;
        private String email;
        private String phone;
        private String logoUrl;
        private Long adminId;
        private Boolean isActive = true;
        private LocalDateTime createdAt = LocalDateTime.now();

        public SchoolBuilder id(Long id) { this.id = id; return this; }
        public SchoolBuilder name(String name) { this.name = name; return this; }
        public SchoolBuilder address(String address) { this.address = address; return this; }
        public SchoolBuilder email(String email) { this.email = email; return this; }
        public SchoolBuilder phone(String phone) { this.phone = phone; return this; }
        public SchoolBuilder logoUrl(String logoUrl) { this.logoUrl = logoUrl; return this; }
        public SchoolBuilder adminId(Long adminId) { this.adminId = adminId; return this; }
        public SchoolBuilder isActive(Boolean isActive) { this.isActive = isActive; return this; }
        public SchoolBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public School build() {
            return new School(id, name, address, email, phone, logoUrl, adminId, isActive, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

    public Long getAdminId() { return adminId; }
    public void setAdminId(Long adminId) { this.adminId = adminId; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
