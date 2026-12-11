
package com.medichannel.specialisation.repository;

import com.medichannel.specialisation.entity.Specialisation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpecialisationRepository
        extends JpaRepository<Specialisation, UUID> {

    List<Specialisation> findByActiveTrueOrderByNameAsc();

    Optional<Specialisation> findByIdAndActiveTrue(UUID id);

    boolean existsByNameIgnoreCase(String name);

}
