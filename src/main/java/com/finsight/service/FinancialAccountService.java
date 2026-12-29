
package com.finsight.service;

import com.finsight.dto.request.CreateAccountRequest;
import com.finsight.entity.FinancialAccount;
import com.finsight.entity.User;
import com.finsight.repository.FinancialAccountRepository;
import com.finsight.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.stream.Collectors;
import com.finsight.dto.response.FinancialAccountResponse;

import com.finsight.dto.request.UpdateAccountRequest;

@Service
public class FinancialAccountService {

    private final FinancialAccountRepository financialAccountRepository;
    private final UserRepository userRepository;

    public FinancialAccountService(
            FinancialAccountRepository financialAccountRepository,
            UserRepository userRepository) {

        this.financialAccountRepository = financialAccountRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public FinancialAccountResponse createAccount(
            CreateAccountRequest request) {

        // Step 1: Get the current authentication
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // Step 2: Extract the authenticated user's email
        String email = authentication.getName();

        // Step 3: Retrieve the user from the database
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user not found"
                ));

        // Step 4: Create a new FinancialAccount entity
        FinancialAccount account = new FinancialAccount();

        account.setAccountName(request.accountName().trim());
        account.setAccountType(request.accountType());
        account.setInstitutionName(
                request.institutionName() == null
                        ? null
                        : request.institutionName().trim()
        );
        account.setCurrentBalance(request.currentBalance());
        account.setCurrency(request.currency());

        // Step 5: Associate the account with the authenticated user
        account.setUser(user);

        // Step 6: Save the account
        FinancialAccount savedAccount =
                financialAccountRepository.save(account);

        return new FinancialAccountResponse(
                savedAccount.getId(),
                savedAccount.getAccountName(),
                savedAccount.getAccountType(),
                savedAccount.getInstitutionName(),
                savedAccount.getCurrentBalance(),
                savedAccount.getCurrency(),
                savedAccount.getCreatedAt(),
                savedAccount.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<FinancialAccountResponse> getAllAccounts() {

        // Step 1: Get the current authentication
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // Step 2: Extract authenticated user's email
        String email = authentication.getName();

        // Step 3: Retrieve the user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user not found"
                ));

        // Step 4: Retrieve accounts belonging to this user
        List<FinancialAccount> accounts =
                financialAccountRepository.findByUserId(user.getId());

        // Step 5: Convert entities into response DTOs
        return accounts.stream()
                .map(account -> new FinancialAccountResponse(
                        account.getId(),
                        account.getAccountName(),
                        account.getAccountType(),
                        account.getInstitutionName(),
                        account.getCurrentBalance(),
                        account.getCurrency(),
                        account.getCreatedAt(),
                        account.getUpdatedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public FinancialAccountResponse getAccountById(Long accountId) {

        // 1. Get the currently authenticated user
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        // 2. Find the user using the email from the JWT
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user not found"
                ));

        // 3. Find the requested financial account
        FinancialAccount account = financialAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Financial account not found"
                ));

        // 4. Verify that the account belongs to the authenticated user
        if (!account.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Financial account not found"
            );
        }

        // 5. Convert the entity into a response DTO
        return new FinancialAccountResponse(
                account.getId(),
                account.getAccountName(),
                account.getAccountType(),
                account.getInstitutionName(),
                account.getCurrentBalance(),
                account.getCurrency(),
                account.getCreatedAt(),
                account.getUpdatedAt()
        );
    }

    @Transactional
    public FinancialAccountResponse updateAccount(
            Long accountId,
            UpdateAccountRequest request) {

        // 1. Get the authenticated user's email
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        // 2. Find the authenticated user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user not found"
                ));

        // 3. Find the account to update
        FinancialAccount account =
                financialAccountRepository.findById(accountId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Financial account not found"
                        ));

        // 4. Verify account ownership
        if (!account.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Financial account not found"
            );
        }

        // 5. Update the account fields
        account.setAccountName(request.accountName().trim());
        account.setAccountType(request.accountType());

        account.setInstitutionName(
                request.institutionName() == null
                        ? null
                        : request.institutionName().trim()
        );

        account.setCurrentBalance(request.currentBalance());
        account.setCurrency(request.currency());

        // 6. Save the updated account
        FinancialAccount updatedAccount =
                financialAccountRepository.save(account);

        // 7. Convert entity into response DTO
        return new FinancialAccountResponse(
                updatedAccount.getId(),
                updatedAccount.getAccountName(),
                updatedAccount.getAccountType(),
                updatedAccount.getInstitutionName(),
                updatedAccount.getCurrentBalance(),
                updatedAccount.getCurrency(),
                updatedAccount.getCreatedAt(),
                updatedAccount.getUpdatedAt()
        );
    }

    @Transactional
    public void deleteAccount(Long accountId) {

        // 1. Get authenticated user's email
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        // 2. Find authenticated user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user not found"
                ));

        // 3. Find the financial account
        FinancialAccount account =
                financialAccountRepository.findById(accountId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Financial account not found"
                        ));

        // 4. Verify ownership
        if (!account.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Financial account not found"
            );
        }

        // 5. Delete the account
        financialAccountRepository.delete(account);
    }


}
