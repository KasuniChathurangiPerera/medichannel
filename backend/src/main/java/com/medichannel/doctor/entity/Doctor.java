
package com.medichannel.doctor.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "doctors")
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "full_name_ciphertext", nullable = false, columnDefinition = "text")
    private String fullNameCiphertext;

    @Column(name = "full_name_hmac", length = 64)
    private String fullNameHmac;

    @Column(name = "slmc_registration_no", nullable = false, length = 40)
    private String slmcRegistrationNo;

    @Column(name = "specialisation_id", nullable = false)
    private UUID specialisationId;

    @Column(name = "qualifications", nullable = false, columnDefinition = "text")
    private String qualifications;

    @Column(name = "bio", columnDefinition = "text")
    private String bio;

    @Column(name = "default_fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal defaultFee;

    @Column(name = "active", nullable = false)
    private boolean active;

    public Doctor() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getFullNameCiphertext() {
        return fullNameCiphertext;
    }

    public void setFullNameCiphertext(String fullNameCiphertext) {
        this.fullNameCiphertext = fullNameCiphertext;
    }

    public String getFullNameHmac() {
        return fullNameHmac;
    }

    public void setFullNameHmac(String fullNameHmac) {
        this.fullNameHmac = fullNameHmac;
    }

    public String getSlmcRegistrationNo() {
        return slmcRegistrationNo;
    }

    public void setSlmcRegistrationNo(String slmcRegistrationNo) {
        this.slmcRegistrationNo = slmcRegistrationNo;
    }

    public UUID getSpecialisationId() {
        return specialisationId;
    }

    public void setSpecialisationId(UUID specialisationId) {
        this.specialisationId = specialisationId;
    }

    public String getQualifications() {
        return qualifications;
    }

    public void setQualifications(String qualifications) {
        this.qualifications = qualifications;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public BigDecimal getDefaultFee() {
        return defaultFee;
    }

    public void setDefaultFee(BigDecimal defaultFee) {
        this.defaultFee = defaultFee;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
