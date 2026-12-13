package com.Drynksinc.usersService.controller;

import com.Drynksinc.usersService.dto.UpdateProfileRequest;
import com.Drynksinc.usersService.dto.UserProfileResponse;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.service.UserService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
@RequestMapping("/users")
@AllArgsConstructor
public class UserController {
    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        Long userId = jwt.getClaim("userId");
        User user = userService.findByID(userId);
        return ResponseEntity.ok(toResponse(user));

    }

    @GetMapping("/{id}")
    public ResponseEntity<UserProfileResponse> getUserByID(@PathVariable Long id) {
        User user = userService.findByID(id);
        return ResponseEntity.ok(toResponse(user));

    }

    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateMyProfile(@AuthenticationPrincipal Jwt jwt,
                                                               @Valid @RequestBody UpdateProfileRequest request){
        Long userId = jwt.getClaim("userId");
        User userUpdated = userService.updateProfile(userId, request);
        return ResponseEntity.ok(toResponse(userUpdated));
    }

    public UserProfileResponse toResponse(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getBirthDate(),
                user.getDescription()
        );
    }


}
