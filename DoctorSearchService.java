
package com.medichannel.doctor.service;

import com.medichannel.doctor.dto.DoctorSearchResponse;
import com.medichannel.doctor.entity.Doctor;
import com.medichannel.doctor.repository.DoctorRepository;
import com.medichannel.room.entity.Room;
import com.medichannel.room.repository.RoomRepository;
import com.medichannel.security.EncryptionService;
import com.medichannel.security.HmacService;
import com.medichannel.session.entity.Session;
import com.medichannel.session.repository.SessionRepository;
import com.medichannel.specialisation.entity.Specialisation;
import com.medichannel.specialisation.repository.SpecialisationRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DoctorSearchService {

    private final DoctorRepository doctorRepository;
    private final SessionRepository sessionRepository;
    private final RoomRepository roomRepository;
    private final SpecialisationRepository specialisationRepository;
    private final EncryptionService encryptionService;

    public DoctorSearchService(
            DoctorRepository doctorRepository,
            SessionRepository sessionRepository,
            RoomRepository roomRepository,
            SpecialisationRepository specialisationRepository,
            EncryptionService encryptionService,
            HmacService hmacService) {

        this.doctorRepository = doctorRepository;
        this.sessionRepository = sessionRepository;
        this.roomRepository = roomRepository;
        this.specialisationRepository = specialisationRepository;
        this.encryptionService = encryptionService;
    }

    public List<DoctorSearchResponse> searchDoctors(
            String name,
            UUID specialisationId,
            LocalDate date,
            String sessionType) {

        // Validate and normalize session type
        if (sessionType != null && !sessionType.isBlank()) {
            sessionType = sessionType.trim().toUpperCase(Locale.ROOT);

            if (!sessionType.equals("PHYSICAL")
                    && !sessionType.equals("ONLINE")) {
                throw new IllegalArgumentException(
                        "Session type must be PHYSICAL or ONLINE."
                );
            }
        } else {
            sessionType = null;
        }

        String nameFilter = (name != null && !name.isBlank())
                ? name.trim().toLowerCase(Locale.ROOT)
                : null;

        List<Doctor> doctors = specialisationId != null
                ? doctorRepository.findBySpecialisationIdAndActiveTrue(specialisationId)
                : doctorRepository.findByActiveTrue();

        List<DoctorSearchResponse> results = new ArrayList<>();

        // Process each doctor
        for (Doctor doctor : doctors) {

            // Decrypt doctor's name and support partial case-insensitive name search
            String doctorName = encryptionService.decrypt(
                    doctor.getFullNameCiphertext()
            );

            if (nameFilter != null && !doctorName.toLowerCase(Locale.ROOT).contains(nameFilter)) {
                continue;
            }

            // Find matching sessions for this doctor
            List<Session> sessions = sessionRepository.searchSessions(
                    doctor.getId(),
                    date,
                    sessionType
            );

            // Get specialisation details
            Specialisation specialisation =
                    specialisationRepository
                            .findByIdAndActiveTrue(doctor.getSpecialisationId())
                            .orElse(null);

            String specialisationName = specialisation != null
                    ? specialisation.getName()
                    : "Not specified";

            // Process sessions
            for (Session session : sessions) {

                // Count booked appointments
                long bookedCount = sessionRepository
                        .countBookedAppointments(session.getId());

                // Calculate available appointments
                int availableCount = Math.max(
                        0,
                        session.getMaxPatients() - (int) bookedCount
                );

                // Get room details if available
                String roomName = null;
                String locationNote = null;

                if (session.getRoomId() != null) {
                    Room room = roomRepository
                            .findByIdAndActiveTrue(session.getRoomId())
                            .orElse(null);

                    if (room != null) {
                        roomName = room.getRoomName();
                        locationNote = room.getLocationNote();
                    }
                }

                // Create doctor search response
                DoctorSearchResponse response =
                        new DoctorSearchResponse(
                                doctor.getId(),
                                doctorName,
                                doctor.getSlmcRegistrationNo(),
                                specialisationName,
                                doctor.getQualifications(),
                                doctor.getBio(),
                                session.getId(),
                                session.getSessionDate(),
                                session.getStartTime(),
                                session.getEndTime(),
                                session.getSessionType(),
                                roomName,
                                locationNote,
                                session.getFeeLkr(),
                                session.getMaxPatients(),
                                (int) bookedCount,
                                availableCount,
                                session.getDelayMinutes(),
                                session.getStatus()
                        );

                results.add(response);
            }
        }

        return results;
    }
}
