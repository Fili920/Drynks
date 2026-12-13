package com.Drynksinc.usersService.service;

import com.Drynksinc.usersService.dto.UpdateProfileRequest;
import com.Drynksinc.usersService.exception.UserAlreadyExistsException;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@AllArgsConstructor
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User registerUser(User user) throws UserAlreadyExistsException {
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            throw new UserAlreadyExistsException(String.format("Usuário '%s' já existe.", user.getUsername()));
        }
        //Encripta a senha antes de guardar, garantindo a segurança já que nem o sistema sabe a senha real
        user.setPassword(passwordEncoder.encode(user.getPassword()));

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


    public User findByID(Long id) {
        return userRepository.findById(id).orElseThrow(
                () -> new UsernameNotFoundException(String.format("Usuário com id '%s' não encontrado.", id)));

    }


    public User updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findByID(userId);
        user.setDescription(request.description());
        return userRepository.save(user);

    }

}
