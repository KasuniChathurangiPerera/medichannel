
package com.medichannel.session.repository;

import com.medichannel.session.entity.Session;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionRepository extends JpaRepository<Session, UUID> {

    List<Session> findByDoctorId(UUID doctorId);

    List<Session> findBySessionDate(LocalDate sessionDate);

    List<Session> findBySessionType(String sessionType);

    @Query("""
        SELECT s
        FROM Session s
        WHERE (:doctorId IS NULL OR s.doctorId = :doctorId)
          AND (:sessionDate IS NULL OR s.sessionDate = :sessionDate)
          AND (:sessionType IS NULL OR s.sessionType = :sessionType)
          AND s.status IN ('OPEN', 'SCHEDULED', 'IN_PROGRESS')
        ORDER BY s.sessionDate ASC, s.startTime ASC
        """)
    List<Session> searchSessions(
            @Param("doctorId") UUID doctorId,
            @Param("sessionDate") LocalDate sessionDate,
            @Param("sessionType") String sessionType
    );

    List<Session> findByDoctorIdAndSessionDateOrderByStartTimeAsc(
            UUID doctorId,
            LocalDate sessionDate
    );

    @Query(value = """
        SELECT COUNT(*)
        FROM appointments
        WHERE session_id = :sessionId
          AND appointment_status <> 'CANCELLED'
        """, nativeQuery = true)
    long countBookedAppointments(
            @Param("sessionId") UUID sessionId
    );

    // Lock a session row before creating an appointment
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM Session s
        WHERE s.id = :sessionId
        """)
    Optional<Session> findByIdForBooking(
            @Param("sessionId") UUID sessionId
    );

    long countByStatusIn(Collection<String> statuses);

    List<Session> findByDoctorIdOrderBySessionDateAscStartTimeAsc(UUID doctorId);

    List<Session> findAllByOrderBySessionDateAscStartTimeAsc();

    List<Session> findBySessionDateOrderByStartTimeAsc(LocalDate sessionDate);

    @Query("""
        SELECT COUNT(s) > 0
        FROM Session s
        WHERE s.doctorId = :doctorId
          AND s.sessionDate = :sessionDate
          AND s.status <> 'CANCELLED'
          AND (:excludeSessionId IS NULL OR s.id <> :excludeSessionId)
          AND s.startTime < :endTime
          AND s.endTime > :startTime
        """)
    boolean existsDoctorOverlap(
            @Param("doctorId") UUID doctorId,
            @Param("sessionDate") LocalDate sessionDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeSessionId") UUID excludeSessionId
    );

    @Query("""
        SELECT COUNT(s) > 0
        FROM Session s
        WHERE s.roomId = :roomId
          AND s.sessionDate = :sessionDate
          AND s.status <> 'CANCELLED'
          AND (:excludeSessionId IS NULL OR s.id <> :excludeSessionId)
          AND s.startTime < :endTime
          AND s.endTime > :startTime
        """)
    boolean existsRoomOverlap(
            @Param("roomId") UUID roomId,
            @Param("sessionDate") LocalDate sessionDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludeSessionId") UUID excludeSessionId
    );
}
