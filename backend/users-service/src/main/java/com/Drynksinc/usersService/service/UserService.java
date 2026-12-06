package com.Drynksinc.usersService.service;

import com.Drynksinc.usersService.exception.UserException;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@AllArgsConstructor
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;

    public User registerUser(User user) throws UserException {
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            throw new UserException(String.format("Usuário '%s' já existe.", user.getUsername()));
        }
        return userRepository.save(user);
    }


    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isEmpty()) {
            throw new UsernameNotFoundException(String.format("Usuário '%s' não encontrado.", username));
        }
        return org.springframework.security.core.userdetails.User.builder()
                .username(username)
                .password(user.get().getPassword())
                .build();
    }


}
