
package com.medichannel.seed;

import com.medichannel.security.EncryptionService;
import com.medichannel.security.HmacService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Component
@Profile("demo-seed")
public class DemoDataSeeder implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final EncryptionService encryptionService;
    private final HmacService hmacService;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(
            JdbcTemplate jdbc,
            EncryptionService encryptionService,
            HmacService hmacService,
            PasswordEncoder passwordEncoder) {

        this.jdbc = jdbc;
        this.encryptionService = encryptionService;
        this.hmacService = hmacService;
        this.passwordEncoder = passwordEncoder;
    }

    private record DoctorData(
            String id,
            String userId,
            String name,
            String email,
            String slmc,
            String specialisation,
            String qualifications,
            String bio,
            BigDecimal fee
    ) {}

    private record SessionData(
            String id,
            String doctorSlmc,
            int dayOffset,
            LocalTime start,
            LocalTime end,
            String type,
            String room,
            int maxPatients,
            int minutes,
            BigDecimal fee
    ) {}

    @Override
    public void run(String... args) {

        List<DoctorData> doctors = List.of(
            new DoctorData(
                "d1000000-0000-0000-0000-000000000001",
                "e1000000-0000-0000-0000-000000000001",
                "Dr. Nadeesha Perera",
                "demo.doctor1@medichannel.test",
                "DEMO-SLMC-001",
                "Cardiology",
                "MBBS, MD Cardiology",
                "Consultant cardiologist - demo profile",
                new BigDecimal("2500.00")
            ),
            new DoctorData(
                "d1000000-0000-0000-0000-000000000002",
                "e1000000-0000-0000-0000-000000000002",
                "Dr. Kasun Fernando",
                "demo.doctor2@medichannel.test",
                "DEMO-SLMC-002",
                "Dermatology",
                "MBBS, MD Dermatology",
                "Consultant dermatologist - demo profile",
                new BigDecimal("2000.00")
            ),
            new DoctorData(
                "d1000000-0000-0000-0000-000000000003",
                "e1000000-0000-0000-0000-000000000003",
                "Dr. Amali Silva",
                "demo.doctor3@medichannel.test",
                "DEMO-SLMC-003",
                "Paediatrics",
                "MBBS, MD Paediatrics",
                "Consultant paediatrician - demo profile",
                new BigDecimal("2200.00")
            ),
            new DoctorData(
                "d1000000-0000-0000-0000-000000000004",
                "e1000000-0000-0000-0000-000000000004",
                "Dr. Tharindu Jayawardena",
                "demo.doctor4@medichannel.test",
                "DEMO-SLMC-004",
                "Neurology",
                "MBBS, MD Neurology",
                "Consultant neurologist - demo profile",
                new BigDecimal("2800.00")
            ),
            new DoctorData(
                "d1000000-0000-0000-0000-000000000005",
                "e1000000-0000-0000-0000-000000000005",
                "Dr. Ishara Wijesinghe",
                "demo.doctor5@medichannel.test",
                "DEMO-SLMC-005",
                "General Medicine",
                "MBBS, MD General Medicine",
                "Consultant physician - demo profile",
                new BigDecimal("1800.00")
            )
        );

        String demoPasswordHash =
                passwordEncoder.encode("Demo@12345");

        // Demo Manager account
        jdbc.update("""
            INSERT INTO users (
                id, role, email_ciphertext, email_hmac,
                password_hash, account_status,
                must_change_password
            )
            VALUES (?, 'MANAGER', ?, ?, ?, 'ACTIVE', FALSE)
            ON CONFLICT (id) DO NOTHING
            """,
            UUID.fromString("e2000000-0000-0000-0000-000000000001"),
            encryptionService.encrypt("demo.manager@medichannel.test"),
            hmacService.generateHmac("demo.manager@medichannel.test"),
            demoPasswordHash
        );

        for (DoctorData doctor : doctors) {
            jdbc.update("""
                INSERT INTO users (
                    id, role, email_ciphertext, email_hmac,
                    password_hash, account_status,
                    must_change_password
                )
                VALUES (?, 'DOCTOR', ?, ?, ?, 'ACTIVE', TRUE)
                ON CONFLICT (id) DO NOTHING
                """,
                UUID.fromString(doctor.userId()),
                encryptionService.encrypt(doctor.email()),
                hmacService.generateHmac(doctor.email()),
                demoPasswordHash
            );

            jdbc.update("""
                INSERT INTO doctors (
                    id, user_id, full_name_ciphertext,
                    full_name_hmac, slmc_registration_no,
                    specialisation_id, qualifications,
                    bio, default_fee, active
                )
                SELECT ?, ?, ?, ?, ?, s.id, ?, ?, ?, TRUE
                FROM specialisations s
                WHERE s.name = ? AND s.active = TRUE
                ON CONFLICT (id) DO NOTHING
                """,
                UUID.fromString(doctor.id()),
                UUID.fromString(doctor.userId()),
                encryptionService.encrypt(doctor.name()),
                hmacService.generateHmac(doctor.name()),
                doctor.slmc(),
                doctor.qualifications(),
                doctor.bio(),
                doctor.fee(),
                doctor.specialisation()
            );
        }

        List<SessionData> sessions = List.of(
            new SessionData(
                "f1000000-0000-0000-0000-000000000001",
                "DEMO-SLMC-001", 1,
                LocalTime.of(9, 0), LocalTime.of(12, 0),
                "PHYSICAL", "Room 01", 30, 10,
                new BigDecimal("2500.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000002",
                "DEMO-SLMC-001", 2,
                LocalTime.of(14, 0), LocalTime.of(17, 0),
                "ONLINE", null, 20, 10,
                new BigDecimal("2500.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000003",
                "DEMO-SLMC-002", 1,
                LocalTime.of(9, 0), LocalTime.of(12, 0),
                "PHYSICAL", "Room 02", 25, 10,
                new BigDecimal("2000.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000004",
                "DEMO-SLMC-002", 3,
                LocalTime.of(14, 0), LocalTime.of(17, 0),
                "ONLINE", null, 20, 10,
                new BigDecimal("2000.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000005",
                "DEMO-SLMC-003", 2,
                LocalTime.of(9, 0), LocalTime.of(12, 0),
                "PHYSICAL", "Room 04", 30, 10,
                new BigDecimal("2200.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000006",
                "DEMO-SLMC-003", 4,
                LocalTime.of(14, 0), LocalTime.of(17, 0),
                "ONLINE", null, 20, 10,
                new BigDecimal("2200.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000007",
                "DEMO-SLMC-004", 3,
                LocalTime.of(9, 0), LocalTime.of(12, 0),
                "PHYSICAL", "Room 01", 25, 10,
                new BigDecimal("2800.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000008",
                "DEMO-SLMC-004", 5,
                LocalTime.of(14, 0), LocalTime.of(17, 0),
                "ONLINE", null, 20, 10,
                new BigDecimal("2800.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000009",
                "DEMO-SLMC-005", 4,
                LocalTime.of(9, 0), LocalTime.of(12, 0),
                "PHYSICAL", "Room 02", 30, 10,
                new BigDecimal("1800.00")
            ),
            new SessionData(
                "f1000000-0000-0000-0000-000000000010",
                "DEMO-SLMC-005", 6,
                LocalTime.of(14, 0), LocalTime.of(17, 0),
                "ONLINE", null, 20, 10,
                new BigDecimal("1800.00")
            )
        );

        for (SessionData session : sessions) {
            jdbc.update("""
                INSERT INTO sessions (
                    id, doctor_id, session_date,
                    start_time, end_time, session_type,
                    room_id, max_patients, minutes_per_patient,
                    fee_lkr, status
                )
                SELECT ?, d.id, CURRENT_DATE + ?,
                       ?, ?, ?, r.id, ?, ?, ?, 'OPEN'
                FROM doctors d
                LEFT JOIN rooms r ON r.room_name = ?
                WHERE d.slmc_registration_no = ?
                  AND (? = 'ONLINE' OR r.id IS NOT NULL)
                ON CONFLICT (id) DO NOTHING
                """,
                UUID.fromString(session.id()),
                session.dayOffset(),
                session.start(),
                session.end(),
                session.type(),
                session.maxPatients(),
                session.minutes(),
                session.fee(),
                session.room(),
                session.doctorSlmc(),
                session.type()
            );
        }

        System.out.println("MediChannel demo data seeding completed.");
    }
}
