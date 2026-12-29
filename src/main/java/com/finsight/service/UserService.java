package com.finsight.service;

import com.finsight.dto.request.RegisterRequest;
import com.finsight.dto.response.UserResponse;
import com.finsight.entity.User;
import com.finsight.exception.EmailAlreadyExistsException;
import com.finsight.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.finsight.dto.response.UserProfileResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse registerUser(RegisterRequest request) {

        String email = request.email().trim().toLowerCase();

        // Check whether the email already exists
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(
                    "An account with this email already exists"
            );
        }

        // Create a new User entity
        User user = new User();

        user.setName(request.name().trim());
        user.setEmail(email);

        // Hash the password before storing it
        user.setPassword(
                passwordEncoder.encode(request.password())
        );

        // Save user in PostgreSQL
        User savedUser = userRepository.save(user);

        // Return response DTO without password
        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getCreatedAt()
        );
    }


    public UserProfileResponse getCurrentUser() {

        // Step 1: Retrieve the current authentication
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // Step 2: Verify that a real user is authenticated
        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication instanceof AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User is not authenticated"
            );
        }

        // Step 3: Get the authenticated user's email
        String email = authentication.getName();

        // Step 4: Retrieve the user from PostgreSQL
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        // Step 5: Convert entity into response DTO
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt()
        );
    }

}