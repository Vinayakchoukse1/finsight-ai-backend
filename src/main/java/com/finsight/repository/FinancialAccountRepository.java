
package com.finsight.repository;

import com.finsight.entity.FinancialAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

import java.util.List;

public interface FinancialAccountRepository
        extends JpaRepository<FinancialAccount, Long> {

    List<FinancialAccount> findByUserId(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM FinancialAccount a WHERE a.id = :accountId")
    Optional<FinancialAccount> findByIdForUpdate(
            @Param("accountId") Long accountId
    );

}
