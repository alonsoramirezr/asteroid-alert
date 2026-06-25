package com.asteroidalert.asteroidalert.domain.service;

import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.User;
import com.asteroidalert.asteroidalert.domain.ports.in.UserUseCase;
import com.asteroidalert.asteroidalert.domain.ports.out.UserRepositoryPort;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.UUID;

public class UserServiceImpl implements UserUseCase {

    private final UserRepositoryPort userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepositoryPort userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Result<User> register(String name, String email, String password, String role, String teamId) {
        if (email == null || email.isBlank())
            return Result.fail("Email cannot be blank", "EMAIL_EMPTY");
        if (password == null || password.isBlank())
            return Result.fail("Password cannot be blank", "PASSWORD_EMPTY");
        if (userRepository.findByEmail(email).isPresent())
            return Result.fail("Email already registered", "EMAIL_DUPLICATE");

        User user = new User(
            UUID.randomUUID().toString(),
            name,
            email,
            passwordEncoder.encode(password),
            role,
            teamId
        );
        return Result.ok(userRepository.save(user));
    }

    @Override
    public Result<User> findByEmail(String email) {
        return userRepository.findByEmail(email)
            .map(Result::ok)
            .orElse(Result.fail("User not found", "USER_NOT_FOUND"));
    }

    @Override
    public Result<User> findById(String id) {
        return userRepository.findById(id)
            .map(Result::ok)
            .orElse(Result.fail("User not found", "USER_NOT_FOUND"));
    }

    @Override
    public Result<List<User>> findAll() {
        return Result.ok(userRepository.findAll());
    }
}
