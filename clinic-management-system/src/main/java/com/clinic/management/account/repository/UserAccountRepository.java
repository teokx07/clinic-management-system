
package com.clinic.management.account.repository;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.common.enums.UserRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<UserAccount> findByEmailAndRole(String email, UserRole role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT account
            FROM UserAccount account
            WHERE account.userAccountId = :userAccountId
            """)
    Optional<UserAccount> findByIdForUpdate(
            @Param("userAccountId") Long userAccountId
    );
}
