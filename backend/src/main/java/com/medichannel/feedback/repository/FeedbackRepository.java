package com.medichannel.feedback.repository;

import com.medichannel.feedback.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, UUID> {

    Optional<Feedback> findByAppointmentId(UUID appointmentId);

    boolean existsByAppointmentId(UUID appointmentId);

    List<Feedback> findAllByOrderByCreatedAtDesc();

    List<Feedback> findByModerationStatusOrderByCreatedAtDesc(String moderationStatus);
}
