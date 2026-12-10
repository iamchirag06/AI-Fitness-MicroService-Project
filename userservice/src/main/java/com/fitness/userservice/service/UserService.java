package com.fitness.userservice.service;

import com.fitness.userservice.dto.FitnessProfileRequest;
import com.fitness.userservice.dto.LoginRequest;
import com.fitness.userservice.dto.LoginResponse;
import com.fitness.userservice.dto.RefreshRequest;
import com.fitness.userservice.dto.RegisterRequest;
import com.fitness.userservice.dto.UserResponse;
import com.fitness.userservice.model.FitnessProfile;
import com.fitness.userservice.model.User;
import com.fitness.userservice.repository.UserRepository;
import com.fitness.userservice.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new EmailAlreadyRegisteredException();

        User user = new User(email, passwordEncoder.encode(request.password()),
                request.firstName().trim(), request.lastName().trim());
        if (hasProfileData(request.goals(), request.experienceLevel(), request.availableEquipment(), request.preferences())) {
            user.setFitnessProfile(new FitnessProfile(request.goals(), request.experienceLevel(),
                    request.availableEquipment(), request.preferences()));
        }
        return UserResponse.from(users.save(user));
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        Optional<User> userOpt = users.findByEmail(email);
        if (userOpt.isEmpty() || !passwordEncoder.matches(request.password(), userOpt.get().getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        User user = userOpt.get();
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String refreshToken = jwtService.generateRefreshToken(user.getId());
        return new LoginResponse(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                accessToken, refreshToken, jwtService.getAccessTokenExpirationMs());
    }

    @Transactional
    public LoginResponse refresh(RefreshRequest request) {
        if (!jwtService.validateToken(request.refreshToken(), "refresh")) {
            throw new InvalidRefreshTokenException();
        }
        UUID userId = jwtService.getUserIdFromToken(request.refreshToken());
        User user = users.findById(userId).orElseThrow(UserNotFoundException::new);
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String newRefreshToken = jwtService.generateRefreshToken(user.getId());
        return new LoginResponse(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                accessToken, newRefreshToken, jwtService.getAccessTokenExpirationMs());
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return UserResponse.from(users.findById(id).orElseThrow(UserNotFoundException::new));
    }

    @Transactional
    public UserResponse updateProfile(UUID id, FitnessProfileRequest request) {
        User user = users.findById(id).orElseThrow(UserNotFoundException::new);
        FitnessProfile profile = user.getFitnessProfile();
        if (profile == null) {
            profile = new FitnessProfile(request.goals(), request.experienceLevel(),
                    request.availableEquipment(), request.preferences());
            user.setFitnessProfile(profile);
        } else {
            profile.update(request.goals(), request.experienceLevel(),
                    request.availableEquipment(), request.preferences());
        }
        return UserResponse.from(user);
    }

    private boolean hasProfileData(String goals, Object experienceLevel, String equipment, String preferences) {
        return goals != null || experienceLevel != null || equipment != null || preferences != null;
    }

    public static class EmailAlreadyRegisteredException extends RuntimeException { }
    public static class UserNotFoundException extends RuntimeException { }
    public static class InvalidCredentialsException extends RuntimeException { }
    public static class InvalidRefreshTokenException extends RuntimeException { }
}