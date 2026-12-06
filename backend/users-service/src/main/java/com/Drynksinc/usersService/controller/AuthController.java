package com.Drynksinc.usersService.controller;

import com.Drynksinc.usersService.exception.UserException;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.service.AuthenticationService;
import com.Drynksinc.usersService.service.UserService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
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

    @PostMapping("/register")
    public ResponseEntity<User> registerUser(@RequestBody User user ) throws UserException, URISyntaxException {
        User userCreated = userService.registerUser(user);
        return ResponseEntity.created(new URI(String.format("/users/%d", userCreated.getId()))).body(userCreated);
    }

    @PostMapping("/login")
    public ResponseEntity<String> loginUser(@RequestBody User user) throws UserException, URISyntaxException {
        String token = authenticationService.authenticate(user);
        return ResponseEntity.ok(token);
    }






}
