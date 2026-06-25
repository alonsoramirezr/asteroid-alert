package com.asteroidalert.asteroidalert.domain.ports.in;

import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.User;
import java.util.List;

public interface UserUseCase {
    Result<User> register(String name, String email, String password, String role, String teamId);
    Result<User> findByEmail(String email);
    Result<User> findById(String id);
    Result<List<User>> findAll();
}
