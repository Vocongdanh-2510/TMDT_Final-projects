package com.taphoaxanh.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

@Entity
@Table(name = "support_tickets")
public class SupportTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Vui lòng nhập họ tên")
    @Column(nullable = false, length = 120)
    private String fullName;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Column(nullable = false, length = 25)
    private String phone;

    @Column(length = 120)
    private String email;

    @NotBlank(message = "Vui lòng nhập chủ đề")
    @Column(nullable = false, length = 180)
    private String subject;

    @NotBlank(message = "Vui lòng nhập nội dung phản hồi")
    @Column(nullable = false, length = 1500)
    private String message;

    @Column(nullable = false, length = 30)
    private String status = "OPEN"; // OPEN, RESOLVED

    @Column(length = 1000)
    private String adminReply;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public SupportTicket() {
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAdminReply() {
        return adminReply;
    }

    public void setAdminReply(String adminReply) {
        this.adminReply = adminReply;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
