package com.asteroidalert.asteroidalert.domain.ports.out;


import com.asteroidalert.asteroidalert.domain.model.User;

import java.util.List;
import java.util.Optional;

public interface UserRepositoryPort {
    Optional<User> findByEmail(String email);
    Optional<User> findById(String id);
    User save(User user);
    List<User> findAll();
}
