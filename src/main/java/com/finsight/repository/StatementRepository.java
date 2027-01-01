package com.finsight.repository;

import com.finsight.entity.Statement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StatementRepository extends JpaRepository<Statement, Long> {

    Optional<Statement> findByUser_IdAndIdempotencyKey(
            Long userId,
            String idempotencyKey
    );

    Optional<Statement> findByIdAndUser_Id(
            Long statementId,
            Long userId
    );

    Page<Statement> findAllByUser_IdOrderByCreatedAtDesc(
            Long userId,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s
        FROM Statement s
        WHERE s.id = :statementId
          AND s.user.id = :userId
        """)
    Optional<Statement> findByIdAndUserIdForUpdate(
            @Param("statementId") Long statementId,
            @Param("userId") Long userId
    );
}