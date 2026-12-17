package com.github.niko91101.financetracker.service;

import com.github.niko91101.financetracker.model.User;
import com.github.niko91101.financetracker.repository.UserRepository;
import com.github.niko91101.financetracker.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь с username " + username + " не найден"));

        return CustomUserDetails
                .builder()
                .password(user.getPassword())
                .userId(user.getId())
                .username(user.getUsername())
                .build();
    }
}
