package com.taphoaxanh.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    @Column(length = 120)
    private String fullName;

    @Column(length = 350)
    private String address;

    @Column
    private Long xuBalance = 0L;

    private LocalDate lastCheckinDate;

    @Column
    private Integer checkinStreak = 0;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Customer() {
    }

    public Customer(String phone, String fullName, String address) {
        this.phone = phone;
        this.fullName = fullName;
        this.address = address;
    }

    public boolean isProfileComplete() {
        return fullName != null && !fullName.isBlank()
                && address != null && !address.isBlank();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public long getXuBalanceValue() {
        return xuBalance != null ? xuBalance : 0L;
    }

    public Long getXuBalance() {
        return xuBalance;
    }

    public void setXuBalance(Long xuBalance) {
        this.xuBalance = xuBalance;
    }

    public LocalDate getLastCheckinDate() {
        return lastCheckinDate;
    }

    public void setLastCheckinDate(LocalDate lastCheckinDate) {
        this.lastCheckinDate = lastCheckinDate;
    }

    public int getCheckinStreakValue() {
        return checkinStreak != null ? checkinStreak : 0;
    }

    public Integer getCheckinStreak() {
        return checkinStreak;
    }

    public void setCheckinStreak(Integer checkinStreak) {
        this.checkinStreak = checkinStreak;
    }

    public boolean hasCheckedInToday() {
        return lastCheckinDate != null && lastCheckinDate.equals(LocalDate.now());
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
