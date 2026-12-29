
package com.finsight.service;

import com.finsight.entity.User;
import com.finsight.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        // Normalize email
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        // Find user in PostgreSQL
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found")
                );

        // Convert database User into Spring Security UserDetails
        return new CustomUserDetails(user);
    }
}
