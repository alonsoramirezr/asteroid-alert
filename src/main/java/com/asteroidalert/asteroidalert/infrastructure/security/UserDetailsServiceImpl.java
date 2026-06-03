package com.asteroidalert.asteroidalert.infrastructure.security;

import com.asteroidalert.asteroidalert.domain.model.Result;
import com.asteroidalert.asteroidalert.domain.model.User;
import com.asteroidalert.asteroidalert.domain.ports.in.UserUseCase;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserUseCase userUseCase;

    public UserDetailsServiceImpl(UserUseCase userUseCase) {
        this.userUseCase = userUseCase;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Result<User> result = userUseCase.findByEmail(username);
        return switch (result) {
            case Result.Success<User> s -> s.value();
            case Result.Failure<User> f -> throw new UsernameNotFoundException(f.errorMessage());
        };
    }
}
