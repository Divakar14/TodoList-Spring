package com.example.todolistapi.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.example.todolistapi.entity.AppUser;
import com.example.todolistapi.exception.InvalidCredentialsException;
import com.example.todolistapi.repository.UserRepository;

@Component
public class AuthenticationFacade {

    private final UserRepository userRepository;

    public AuthenticationFacade(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public AppUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal userPrincipal)) {
            throw new InvalidCredentialsException("Authentication required");
        }
        return userRepository.findById(userPrincipal.getId())
            .orElseThrow(() -> new InvalidCredentialsException("Authenticated user not found"));
    }
}
