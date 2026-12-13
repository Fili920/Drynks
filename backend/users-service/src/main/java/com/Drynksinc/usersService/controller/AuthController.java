package com.Drynksinc.usersService.controller;

import com.Drynksinc.usersService.dto.AuthResponse;
import com.Drynksinc.usersService.dto.LoginRequest;
import com.Drynksinc.usersService.dto.RegisterRequest;
import com.Drynksinc.usersService.exception.UserAlreadyExistsException;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.repository.UserRepository;
import com.Drynksinc.usersService.service.AuthenticationService;
import com.Drynksinc.usersService.service.UserService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URISyntaxException;

@RestController //fala pro Spring
@RequestMapping("/auth")
@AllArgsConstructor
public class AuthController {
    private final AuthenticationService authenticationService;
    private final UserService userService;
    private final UserRepository userRepository;

    //Usei o RegisterRequest e o AuthRequest para evitar expor a senha
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> registerUser(
            @Valid @RequestBody RegisterRequest request ) throws UserAlreadyExistsException, URISyntaxException {
        User newUser = new User();
        newUser.setUsername(request.username());
        newUser.setPassword(request.password());
        newUser.setBirthDate(request.birthDate());
        newUser.setDescription(request.description());

        User userCreated = userService.registerUser(newUser);
        AuthResponse response = new AuthResponse(null, userCreated.getId(), userCreated.getUsername());
        return ResponseEntity
                .created(new URI(String.format("/users/%d", userCreated.getId()))).body(response);
    }

    //Uso o AuthResponse pelo mesmo motivo que em registerUser
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> loginUser(@RequestBody LoginRequest request) throws UsernameNotFoundException, URISyntaxException {

        User loginUser = new User();
        loginUser.setUsername(request.username());
        loginUser.setPassword(request.password());

        String token = authenticationService.authenticate(loginUser);
        User fullUser = userRepository.findByUsername(request.username())
                .orElseThrow(
                        () -> new UsernameNotFoundException(
                                String.format("Usuário %s não foi encontrado", loginUser.getUsername())));

        return ResponseEntity.ok(new AuthResponse(token, fullUser.getId(), fullUser.getUsername()));
    }






}
