
package com.clinic.management.account.repository;

import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.common.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<UserAccount> findByEmailAndRole(String email, UserRole role);

    @Query(value = """
            SELECT *
            FROM user_accounts
            WHERE user_account_id = :userAccountId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<UserAccount> findByIdForUpdate(
            @Param("userAccountId") Long userAccountId
    );
}
