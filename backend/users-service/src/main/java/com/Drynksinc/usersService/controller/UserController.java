package com.Drynksinc.usersService.controller;

import com.Drynksinc.usersService.dto.AvatarUpdateResponse;
import com.Drynksinc.usersService.dto.UpdateProfileRequest;
import com.Drynksinc.usersService.dto.UserProfileResponse;
import com.Drynksinc.usersService.dto.UserSummaryResponse;
import com.Drynksinc.usersService.exception.ConflictException;
import com.Drynksinc.usersService.exception.InvalidDataException;
import com.Drynksinc.usersService.exception.UserNotFoundException;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.service.FollowService;
import com.Drynksinc.usersService.service.UserService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/users")
@AllArgsConstructor
public class UserController {
    private final UserService userService;
    private final FollowService followService;


    @GetMapping
    public ResponseEntity<List<UserSummaryResponse>> searchUsers(
            @RequestParam(name = "search", required = false, defaultValue = "") String search
    ) {
        return ResponseEntity.ok(userService.searchUsers(search));
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        Long userId = jwt.getClaim("userId");
        User user = userService.findByID(userId);
        return ResponseEntity.ok(buildProfileResponse(user, userId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserProfileResponse> getUserByID(@AuthenticationPrincipal Jwt jwt,
                                                           @PathVariable Long id) {
        Long currentUserId = (jwt != null) ? jwt.getClaim("userId") : null;
        User user = userService.findByID(id);
        return ResponseEntity.ok(buildProfileResponse(user, currentUserId));
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateMyProfile(@AuthenticationPrincipal Jwt jwt,
                                                               @Valid @RequestBody UpdateProfileRequest request){
        Long userId = jwt.getClaim("userId");
        User userUpdated = userService.updateProfile(userId, request);
        return ResponseEntity.ok(toResponse(userUpdated));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AvatarUpdateResponse> updateProfilePicture(@AuthenticationPrincipal Jwt jwt,
                                                                     @RequestParam("file") MultipartFile file) throws InvalidDataException {
        Long userId = jwt.getClaim("userId");
        User user = userService.updateProfilePicture(userId, file);
        return ResponseEntity.ok(new AvatarUpdateResponse("Foto de perfil atualizada com sucesso.", user.getProfilePictureUrl()));

    }

    @PostMapping("/{userId}/follow")
    public ResponseEntity<Void> followUser(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable Long userId) throws ConflictException, InvalidDataException {
        Long currentUserId = jwt.getClaim("userId");
        followService.follow(currentUserId, userId);
        return ResponseEntity.noContent().build();

    }

    @DeleteMapping("/{userId}/follow")
    public ResponseEntity<Void> unfollowUser(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable Long userId) throws ConflictException {
        Long currentUserId = jwt.getClaim("userId");
        followService.unfollow(currentUserId, userId);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/{userId}/followers")
    public ResponseEntity<Page<UserSummaryResponse>> getFollowers(
            @PathVariable Long userId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable
    ) throws UserNotFoundException {
        return ResponseEntity.ok(followService.getFollowers(userId, pageable));
    }

    @GetMapping("/{userId}/following")
    public ResponseEntity<Page<UserSummaryResponse>> getFollowing(
            @PathVariable Long userId,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable
    ) throws UserNotFoundException {
        return ResponseEntity.ok(followService.getFollowing(userId, pageable));
    }


    public UserProfileResponse toResponse(User user) {
        return toResponse(user, 0L, 0L, false);
    }

    public UserProfileResponse toResponse(User user, long followersCount, long followingCount, boolean isFollowing) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getBirthDate(),
                user.getDescription(),
                user.getProfilePictureUrl(),
                user.getCreatedAt(),
                followersCount,
                followingCount,
                isFollowing
        );
    }

    private UserProfileResponse buildProfileResponse(User user, Long currentUserId) {
        long followersCount = followService.countFollowers(user.getId());
        long followingCount = followService.countFollowing(user.getId());
        boolean isFollowing = followService.isFollowing(currentUserId, user.getId());
        return toResponse(user, followersCount, followingCount, isFollowing);
    }


}
