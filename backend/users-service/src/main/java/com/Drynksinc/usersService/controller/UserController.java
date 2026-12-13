package com.Drynksinc.usersService.controller;

import com.Drynksinc.usersService.dto.UpdateProfileRequest;
import com.Drynksinc.usersService.dto.UserProfileResponse;
import com.Drynksinc.usersService.exception.ConflictException;
import com.Drynksinc.usersService.exception.InvalidDataException;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.service.FollowService;
import com.Drynksinc.usersService.service.UserService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/users")
@AllArgsConstructor
public class UserController {
    private final UserService userService;
    private final FollowService followService;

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

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserProfileResponse> updateProfilePicture(@AuthenticationPrincipal Jwt jwt,
                                                                    @RequestParam("file") MultipartFile file) throws InvalidDataException {
        Long userId = jwt.getClaim("userId");
        User user = userService.updateProfilePicture(userId, file);
        return ResponseEntity.ok(toResponse(user));

    }

    @PostMapping("/{id}/follow")
    public ResponseEntity<Void> followUser(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable Long userId) throws ConflictException, InvalidDataException {
        Long currentUserId = jwt.getClaim("userId");
        followService.follow(currentUserId, userId);
        return ResponseEntity.noContent().build();

    }

    @DeleteMapping("/{id}/follow")
    public ResponseEntity<Void> unfollowUser(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable Long userId) throws ConflictException {
        Long currentUserId = jwt.getClaim("userId");
        followService.unfollow(currentUserId, userId);
        return ResponseEntity.noContent().build();
    }


    public UserProfileResponse toResponse(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getBirthDate(),
                user.getDescription(),
                user.getProfilePictureUrl()
        );
    }


}
