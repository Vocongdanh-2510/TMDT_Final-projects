package com.taphoaxanh.model;

import jakarta.persistence.*;

@Entity
@Table(name = "bank_configs")
public class BankConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String bankCode;

    @Column(nullable = false, length = 120)
    private String bankName;

    @Column(nullable = false, length = 40)
    private String accountNumber;

    @Column(nullable = false, length = 120)
    private String accountName;

    @Column(nullable = false, length = 30)
    private String qrTemplate = "compact2";

    public BankConfig() {
    }

    public BankConfig(String bankCode, String bankName, String accountNumber, String accountName) {
        this.bankCode = bankCode;
        this.bankName = bankName;
        this.accountNumber = accountNumber;
        this.accountName = accountName;
        this.qrTemplate = "compact2";
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBankCode() {
        return bankCode;
    }

    public void setBankCode(String bankCode) {
        this.bankCode = bankCode;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public String getQrTemplate() {
        return qrTemplate;
    }

    public void setQrTemplate(String qrTemplate) {
        this.qrTemplate = qrTemplate;
    }
}
