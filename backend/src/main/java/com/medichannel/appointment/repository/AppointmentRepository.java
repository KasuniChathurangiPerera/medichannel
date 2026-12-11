
package com.medichannel.appointment.repository;

import com.medichannel.appointment.entity.Appointment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AppointmentRepository
        extends JpaRepository<Appointment, UUID> {

    List<Appointment> findByPatientIdOrderByBookedAtDesc(
            UUID patientId
    );

    long countBySessionIdAndAppointmentStatusNot(
            UUID sessionId,
            String appointmentStatus
    );

    Optional<Appointment> findFirstBySessionIdOrderByAppointmentNumberDesc(
            UUID sessionId
    );

    boolean existsBySessionIdAndPatientIdAndAppointmentStatusNot(
            UUID sessionId,
            UUID patientId,
            String appointmentStatus
    );

    @Query(value = """
        SELECT COUNT(*)
        FROM appointments
        WHERE session_id = :sessionId
          AND appointment_number < :appointmentNumber
          AND appointment_status IN (
              'BOOKED',
              'ARRIVED',
              'IN_CONSULTATION'
          )
        """, nativeQuery = true)
    int countPatientsBeforeMe(
            @Param("sessionId") UUID sessionId,
            @Param("appointmentNumber") short appointmentNumber
    );

    List<Appointment> findBySessionIdOrderByAppointmentNumberAsc(UUID sessionId);

    List<Appointment> findBySessionIdAndAppointmentStatusInOrderByAppointmentNumberAsc(
            UUID sessionId,
            Collection<String> statuses
    );

    Optional<Appointment> findFirstBySessionIdAndAppointmentStatusInOrderByAppointmentNumberAsc(
            UUID sessionId,
            Collection<String> statuses
    );

    Optional<Appointment> findByBookingReference(String bookingReference);
}
