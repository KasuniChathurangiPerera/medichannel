package com.medichannel.security;

import com.medichannel.appointment.entity.Appointment;
import com.medichannel.appointment.repository.AppointmentRepository;
import com.medichannel.consultation.entity.Consultation;
import com.medichannel.consultation.repository.ConsultationRepository;
import com.medichannel.doctor.repository.DoctorRepository;
import com.medichannel.patient.repository.PatientRepository;
import com.medichannel.session.repository.SessionRepository;
import com.medichannel.user.entity.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Central privacy guard enforcing that medical data (consultation notes,
 * prescriptions, reasons for visit, and consultation chat messages) is visible
 * ONLY to the patient (CUSTOMER) and the treating DOCTOR, and NEVER to ADMIN or MANAGER.
 */
@Service
@SuppressWarnings("null")
public class ConsultationAccessService {

    private final ConsultationRepository consultationRepository;
    private final AppointmentRepository appointmentRepository;
    private final SessionRepository sessionRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public ConsultationAccessService(
            ConsultationRepository consultationRepository,
            AppointmentRepository appointmentRepository,
            SessionRepository sessionRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository) {
        this.consultationRepository = consultationRepository;
        this.appointmentRepository = appointmentRepository;
        this.sessionRepository = sessionRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
    }

    @Transactional(readOnly = true)
    public boolean canAccessConsultation(UUID userId, String roleName, UUID consultationId) {
        if (userId == null || roleName == null || consultationId == null) {
            return false;
        }
        Role role = parseRole(roleName);
        if (role == null || role == Role.ADMIN || role == Role.MANAGER) {
            return false;
        }

        Consultation consultation = consultationRepository.findById(consultationId).orElse(null);
        if (consultation == null) {
            return false;
        }
        return canAccessAppointmentMedicalData(userId, role, consultation.getAppointmentId());
    }

    @Transactional(readOnly = true)
    public boolean canAccessAppointmentMedicalData(UUID userId, String roleName, UUID appointmentId) {
        if (userId == null || roleName == null || appointmentId == null) {
            return false;
        }
        Role role = parseRole(roleName);
        if (role == null || role == Role.ADMIN || role == Role.MANAGER) {
            return false;
        }
        return canAccessAppointmentMedicalData(userId, role, appointmentId);
    }

    public void requireConsultationAccess(UUID userId, String roleName, UUID consultationId) {
        if (!canAccessConsultation(userId, roleName, consultationId)) {
            throw new AccessDeniedException("Medical data is restricted to the patient and treating doctor.");
        }
    }

    public void requireAppointmentMedicalAccess(UUID userId, String roleName, UUID appointmentId) {
        if (!canAccessAppointmentMedicalData(userId, roleName, appointmentId)) {
            throw new AccessDeniedException("Medical data is restricted to the patient and treating doctor.");
        }
    }

    private boolean canAccessAppointmentMedicalData(UUID userId, Role role, UUID appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId).orElse(null);
        if (appointment == null) {
            return false;
        }

        if (role == Role.CUSTOMER) {
            return patientRepository.findByUserId(userId)
                    .map(patient -> patient.getId().equals(appointment.getPatientId()))
                    .orElse(false);
        }

        if (role == Role.DOCTOR) {
            UUID sessionId = appointment.getSessionId();
            if (sessionId == null) {
                return false;
            }
            return sessionRepository.findById(sessionId)
                    .flatMap(session -> doctorRepository.findByUserId(userId)
                            .map(doctor -> doctor.getId().equals(session.getDoctorId())))
                    .orElse(false);
        }

        return false;
    }

    private Role parseRole(String roleName) {
        try {
            String clean = roleName.startsWith("ROLE_") ? roleName.substring(5) : roleName;
            return Role.fromString(clean);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
