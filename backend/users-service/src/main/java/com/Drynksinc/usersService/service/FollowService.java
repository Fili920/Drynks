package com.Drynksinc.usersService.service;

import com.Drynksinc.usersService.dto.UserSummaryResponse;
import com.Drynksinc.usersService.exception.ConflictException;
import com.Drynksinc.usersService.exception.InvalidDataException;
import com.Drynksinc.usersService.exception.UserNotFoundException;
import com.Drynksinc.usersService.model.Follow;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.repository.FollowRepository;
import com.Drynksinc.usersService.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FollowService {

    private FollowRepository followRepository;
    private UserService userService;

    public FollowService(FollowRepository followRepository, UserService userService) {
        this.followRepository = followRepository;
        this.userService = userService;
    }

    public void follow (Long followerId, Long followingId) throws InvalidDataException, ConflictException {

        if(followerId.equals(followingId)) {
            throw new InvalidDataException("Usuário não pode seguir a si mesmo.");
        }

        if(followRepository.existsByFollowerIdAndFollowingId(followerId, followingId)) {
            throw new ConflictException("Já estás a seguir o utilizador.");
        }

        User follower = userService.findByID(followerId);
        User following = userService.findByID(followingId);

        followRepository.save(new Follow(follower, following));


    }

    public void unfollow (Long followerId, Long followingId) throws ConflictException {
        Follow follow = followRepository.findByFollowerIdAndFollowingId(followerId, followingId)
                .orElseThrow(() -> new ConflictException("Não estás a seguir este utilizador."));
        followRepository.delete(follow);
    }

    public Page<UserSummaryResponse> getFollowers(Long userId, Pageable pageable) throws UserNotFoundException {
        if (!userService.existsByID(userId)) {
            throw new UserNotFoundException("Utilizador não encontrado");
        }

        return followRepository.findByFollowingId(userId, pageable)
                .map(follow -> {
                    User follower = follow.getFollower();
                    return new UserSummaryResponse(
                            follower.getId(),
                            follower.getUsername(),
                            follower.getProfilePictureUrl()
                    );
                });
    }

    public Page<UserSummaryResponse> getFollowing(Long userId, Pageable pageable) throws UserNotFoundException {
        if (!userService.existsByID(userId)) {
            throw new UserNotFoundException("Utilizador não encontrado");
        }

        return followRepository.findByFollowerId(userId, pageable)
                .map(follow -> {
                    User following = follow.getFollowing();
                    return new UserSummaryResponse(
                            following.getId(),
                            following.getUsername(),
                            following.getProfilePictureUrl()
                    );
                });
    }

    public long countFollowers(Long userId) {
        return followRepository.countByFollowingId(userId);
    }

    public long countFollowing(Long userId) {
        return followRepository.countByFollowerId(userId);
    }

    public boolean isFollowing(Long currentUserId, Long targetUserId) {
        if (currentUserId == null || currentUserId.equals(targetUserId)) {
            return false;
        }
        return followRepository.existsByFollowerIdAndFollowingId(currentUserId, targetUserId);
    }


}
