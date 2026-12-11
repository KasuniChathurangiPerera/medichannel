
package com.medichannel.user.repository;

import com.medichannel.user.entity.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserAccountRepository
        extends JpaRepository<UserAccount, UUID> {

    Optional<UserAccount> findByEmailHmac(String emailHmac);

    boolean existsByEmailHmac(String emailHmac);

    boolean existsByRole(String role);

    @Query("""
        SELECT COUNT(u) > 0
        FROM UserAccount u
        WHERE u.role = :role
          AND u.passwordHash NOT LIKE CONCAT(:prefix, '%')
        """)
    boolean existsByRoleAndPasswordHashNotStartingWith(
            @Param("role") String role,
            @Param("prefix") String prefix
    );

    Page<UserAccount> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<UserAccount> findByRoleOrderByCreatedAtDesc(String role, Pageable pageable);

    long countByRole(String role);

    long countByAccountStatus(String accountStatus);

}
