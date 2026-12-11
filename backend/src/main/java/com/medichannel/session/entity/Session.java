
package com.medichannel.session.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "sessions")
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "doctor_id", nullable = false)
    private UUID doctorId;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "session_type", nullable = false, length = 10)
    private String sessionType;

    @Column(name = "room_id")
    private UUID roomId;

    @Column(name = "max_patients", nullable = false)
    private short maxPatients;

    @Column(name = "minutes_per_patient", nullable = false)
    private short minutesPerPatient;

    @Column(name = "fee_lkr", nullable = false, precision = 12, scale = 2)
    private BigDecimal feeLkr;

    @Column(name = "delay_minutes", nullable = false)
    private int delayMinutes;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "now_serving_number", nullable = false)
    private short nowServingNumber;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public Session() {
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

    public UUID getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(UUID doctorId) {
        this.doctorId = doctorId;
    }

    public LocalDate getSessionDate() {
        return sessionDate;
    }

    public void setSessionDate(LocalDate sessionDate) {
        this.sessionDate = sessionDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getSessionType() {
        return sessionType;
    }

    public void setSessionType(String sessionType) {
        this.sessionType = sessionType;
    }

    public UUID getRoomId() {
        return roomId;
    }

    public void setRoomId(UUID roomId) {
        this.roomId = roomId;
    }

    public short getMaxPatients() {
        return maxPatients;
    }

    public void setMaxPatients(short maxPatients) {
        this.maxPatients = maxPatients;
    }

    public short getMinutesPerPatient() {
        return minutesPerPatient;
    }

    public void setMinutesPerPatient(short minutesPerPatient) {
        this.minutesPerPatient = minutesPerPatient;
    }

    public BigDecimal getFeeLkr() {
        return feeLkr;
    }

    public void setFeeLkr(BigDecimal feeLkr) {
        this.feeLkr = feeLkr;
    }

    public int getDelayMinutes() {
        return delayMinutes;
    }

    public void setDelayMinutes(int delayMinutes) {
        this.delayMinutes = delayMinutes;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public short getNowServingNumber() {
        return nowServingNumber;
    }

    public void setNowServingNumber(short nowServingNumber) {
        this.nowServingNumber = nowServingNumber;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
