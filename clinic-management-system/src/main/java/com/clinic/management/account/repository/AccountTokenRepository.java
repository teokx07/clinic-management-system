
package com.clinic.management.account.repository;

import com.clinic.management.account.entity.AccountToken;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.common.enums.AccountTokenType;
import com.clinic.management.patient.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AccountTokenRepository
        extends JpaRepository<AccountToken, Long> {

    Optional<AccountToken> findByTokenHash(String tokenHash);

    @Query(value = """
            SELECT *
            FROM account_tokens
            WHERE token_hash = :tokenHash
            FOR UPDATE
            """, nativeQuery = true)
    Optional<AccountToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    List<AccountToken> findAllByUserAccountAndTokenType(
            UserAccount userAccount,
            AccountTokenType tokenType
    );

    List<AccountToken> findAllByPatientAndTokenType(
            Patient patient,
            AccountTokenType tokenType
    );

    List<AccountToken> findAllByUserAccountAndTokenTypeAndUsedAtIsNull(
            UserAccount userAccount,
            AccountTokenType tokenType
    );

    boolean existsByUserAccountAndTokenTypeAndCreatedAtAfter(
            UserAccount userAccount,
            AccountTokenType tokenType,
            LocalDateTime createdAt
    );

    List<AccountToken> findAllByPatientAndTokenTypeAndUsedAtIsNull(
            Patient patient,
            AccountTokenType tokenType
    );
}
