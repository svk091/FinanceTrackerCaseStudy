package com.financetracker.service;

import com.financetracker.dto.AuthResponse;
import com.financetracker.dto.LoginRequest;
import com.financetracker.dto.SignupRequest;
import com.financetracker.entity.Category;
import com.financetracker.entity.TransactionType;
import com.financetracker.entity.User;
import com.financetracker.exception.BadRequestException;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.UserRepository;
import com.financetracker.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already registered");
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .build();

        user = userRepository.save(user);
        seedDefaultCategories(user);

        String token = jwtTokenProvider.generateToken(user);
        return buildAuthResponse(user, token);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BadRequestException("User not found"));

        String token = jwtTokenProvider.generateToken(user);
        return buildAuthResponse(user, token);
    }

    private void seedDefaultCategories(User user) {
        List<Category> defaults = List.of(
                Category.builder().name("Salary").type(TransactionType.INCOME).user(user).build(),
                Category.builder().name("Freelance").type(TransactionType.INCOME).user(user).build(),
                Category.builder().name("Food").type(TransactionType.EXPENSE).user(user).build(),
                Category.builder().name("Transport").type(TransactionType.EXPENSE).user(user).build(),
                Category.builder().name("Utilities").type(TransactionType.EXPENSE).user(user).build(),
                Category.builder().name("Entertainment").type(TransactionType.EXPENSE).user(user).build(),
                Category.builder().name("Shopping").type(TransactionType.EXPENSE).user(user).build(),
                Category.builder().name("Healthcare").type(TransactionType.EXPENSE).user(user).build()
        );
        categoryRepository.saveAll(defaults);
    }

    private AuthResponse buildAuthResponse(User user, String token) {
        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .userId(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .build();
    }
}
