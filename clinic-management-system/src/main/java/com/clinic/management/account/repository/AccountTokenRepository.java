
package com.clinic.management.account.repository;

import com.clinic.management.account.entity.AccountToken;
import com.clinic.management.account.entity.UserAccount;
import com.clinic.management.common.enums.AccountTokenType;
import com.clinic.management.patient.entity.Patient;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountTokenRepository
        extends JpaRepository<AccountToken, Long> {

    Optional<AccountToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT token
            FROM AccountToken token
            WHERE token.tokenHash = :tokenHash
            """)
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

    List<AccountToken> findAllByPatientAndTokenTypeAndUsedAtIsNull(
            Patient patient,
            AccountTokenType tokenType
    );
}
