
package com.medichannel.doctor.repository;

import com.medichannel.doctor.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, UUID> {

    // Find an active doctor using the exact HMAC value
    Optional<Doctor> findByFullNameHmacAndActiveTrue(String fullNameHmac);

    // Get all active doctors
    List<Doctor> findByActiveTrue();

    // Find active doctors by specialisation
    List<Doctor> findBySpecialisationIdAndActiveTrue(UUID specialisationId);

    // Find a doctor by ID
    Optional<Doctor> findByIdAndActiveTrue(UUID id);

    Optional<Doctor> findByUserId(UUID userId);

    boolean existsBySlmcRegistrationNo(String slmcRegistrationNo);

    long countByActiveTrue();

    // Search active doctors by exact HMAC and specialisation
    @Query("""
        SELECT d
        FROM Doctor d
        WHERE d.active = true
          AND d.fullNameHmac = :nameHmac
          AND (:specialisationId IS NULL
               OR d.specialisationId = :specialisationId)
        """)
    List<Doctor> searchByNameAndSpecialisation(
            @Param("nameHmac") String nameHmac,
            @Param("specialisationId") UUID specialisationId
    );
}
