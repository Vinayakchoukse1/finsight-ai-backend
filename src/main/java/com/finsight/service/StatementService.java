package com.finsight.service;

import com.finsight.dto.request.CreateStatementUploadRequest;
import com.finsight.dto.response.StatementResponse;
import com.finsight.dto.response.StatementUploadResponse;
import com.finsight.entity.Statement;
import com.finsight.entity.User;
import com.finsight.enums.StatementStatus;
import com.finsight.repository.StatementRepository;
import com.finsight.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.s3.model.S3Exception;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.finsight.entity.FinancialAccount;
import com.finsight.repository.FinancialAccountRepository;


@Service
public class StatementService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "text/csv"
    );

    private final StatementRepository statementRepository;
    private final UserRepository userRepository;
    private final S3StorageService s3StorageService;
    private final FinancialAccountRepository accountRepository;

    public StatementService(
            StatementRepository statementRepository,
            UserRepository userRepository,
            FinancialAccountRepository accountRepository,
            S3StorageService s3StorageService
    ) {
        this.statementRepository = statementRepository;
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.s3StorageService = s3StorageService;
    }

    @Transactional(readOnly = true)
    public Page<StatementResponse> getMyStatements(Pageable pageable) {
        User user = getAuthenticatedUser();

        return statementRepository
                .findAllByUser_IdOrderByCreatedAtDesc(user.getId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public StatementResponse getMyStatement(Long statementId) {
        User user = getAuthenticatedUser();

        Statement statement = statementRepository
                .findByIdAndUser_Id(statementId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Statement not found"
                ));

        return toResponse(statement);
    }

    @Transactional
    public StatementUploadResponse createUploadIntent(
            CreateStatementUploadRequest request,
            String idempotencyKey
    ) {
        String normalizedKey = idempotencyKey == null
                ? ""
                : idempotencyKey.trim();

        if (normalizedKey.isBlank() || normalizedKey.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid Idempotency-Key header is required"
            );
        }

        String contentType = request.contentType()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Only PDF and CSV statements are supported"
            );
        }

        if (request.fileSizeBytes() > MAX_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Statement file must be 10 MB or smaller"
            );
        }

        User user = getAuthenticatedUser();

        FinancialAccount account = accountRepository.findById(request.accountId())
                .filter(found -> found.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"
                ));

        Statement existingStatement = statementRepository
                .findByUser_IdAndIdempotencyKey(user.getId(), normalizedKey)
                .orElse(null);

        if (existingStatement != null) {
            boolean sameRequest =
                    existingStatement.getAccount() != null
                            && existingStatement.getAccount().getId().equals(account.getId())
                            && existingStatement.getOriginalFilename()
                            .equals(request.originalFilename().trim())
                            && existingStatement.getContentType().equals(contentType)
                            && existingStatement.getFileSizeBytes()
                            == request.fileSizeBytes();

            if (!sameRequest) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This Idempotency-Key was already used for a different request"
                );
            }

            if (existingStatement.getStatus() != StatementStatus.PENDING_UPLOAD) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This statement is no longer waiting for an upload"
                );
            }

            return createUploadResponse(existingStatement);
        }

        Statement statement = Statement.pendingUpload(
                user,
                request.originalFilename().trim(),
                "statements/" + user.getId() + "/" + UUID.randomUUID(),
                contentType,
                request.fileSizeBytes(),
                normalizedKey
        );

        statement.setAccount(account);
        statement.setUser(user);
        statement.setOriginalFilename(request.originalFilename().trim());
        statement.setContentType(contentType);
        statement.setFileSizeBytes(request.fileSizeBytes());
        statement.setIdempotencyKey(normalizedKey);
        statement.setStatus(StatementStatus.PENDING_UPLOAD);
        statement.setObjectKey(
                "statements/" + user.getId() + "/" + UUID.randomUUID()
        );

        Statement savedStatement = statementRepository.save(statement);

        return createUploadResponse(savedStatement);
    }

    private StatementUploadResponse createUploadResponse(Statement statement) {
        S3StorageService.PresignedUpload upload =
                s3StorageService.createPutUploadUrl(
                        statement.getObjectKey(),
                        statement.getContentType()
                );

        return new StatementUploadResponse(
                statement.getId(),
                upload.url(),
                upload.expiresAt(),
                statement.getStatus()
        );
    }

    private User getAuthenticatedUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user not found"
                ));
    }

    private StatementResponse toResponse(Statement statement) {
        return new StatementResponse(
                statement.getId(),
                statement.getAccount() == null
                        ? null
                        : statement.getAccount().getId(),
                statement.getOriginalFilename(),
                statement.getContentType(),
                statement.getFileSizeBytes(),
                statement.getStatus(),
                statement.getCreatedAt(),
                statement.getUploadedAt(),
                statement.getProcessedAt(),
                statement.getFailureReason()
        );
    }

    @Transactional
    public StatementResponse completeUpload(Long statementId) {
        User user = getAuthenticatedUser();

        Statement statement = statementRepository
                .findByIdAndUser_Id(statementId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Statement not found"
                ));

        if (statement.getStatus() != StatementStatus.PENDING_UPLOAD) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Statement is not waiting for an upload"
            );
        }

        S3StorageService.ObjectMetadata metadata;

        try {
            metadata = s3StorageService.getObjectMetadata(
                    statement.getObjectKey()
            );
        } catch (S3Exception exception) {
            if (exception.statusCode() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The uploaded file was not found in S3"
                );
            }
            throw exception;
        }

        boolean sizeMatches =
                metadata.fileSizeBytes() != null
                        && metadata.fileSizeBytes() == statement.getFileSizeBytes();

        boolean contentTypeMatches =
                metadata.contentType() != null
                        && metadata.contentType()
                        .equalsIgnoreCase(statement.getContentType());

        if (!sizeMatches || !contentTypeMatches) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Uploaded file metadata does not match the upload request"
            );
        }

        statement.setStatus(StatementStatus.UPLOADED);
        statement.setUploadedAt(LocalDateTime.now());

        Statement updatedStatement = statementRepository.save(statement);

        return toResponse(updatedStatement);
    }
}