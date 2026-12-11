package com.medichannel.consultation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "consultations")
public class Consultation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "appointment_id", nullable = false, unique = true)
    private UUID appointmentId;

    @Column(name = "diagnosis_ciphertext", columnDefinition = "text")
    private String diagnosisCiphertext;

    @Column(name = "advice_ciphertext", columnDefinition = "text")
    private String adviceCiphertext;

    @Column(name = "prescription_ciphertext", columnDefinition = "text")
    private String prescriptionCiphertext;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "ended_at")
    private OffsetDateTime endedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public Consultation() {
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(UUID appointmentId) {
        this.appointmentId = appointmentId;
    }

    public String getDiagnosisCiphertext() {
        return diagnosisCiphertext;
    }

    public void setDiagnosisCiphertext(String diagnosisCiphertext) {
        this.diagnosisCiphertext = diagnosisCiphertext;
    }

    public String getAdviceCiphertext() {
        return adviceCiphertext;
    }

    public void setAdviceCiphertext(String adviceCiphertext) {
        this.adviceCiphertext = adviceCiphertext;
    }

    public String getPrescriptionCiphertext() {
        return prescriptionCiphertext;
    }

    public void setPrescriptionCiphertext(String prescriptionCiphertext) {
        this.prescriptionCiphertext = prescriptionCiphertext;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(OffsetDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public OffsetDateTime getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(OffsetDateTime endedAt) {
        this.endedAt = endedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
