package com.Drynksinc.usersService.service;

import com.Drynksinc.usersService.exception.ConflictException;
import com.Drynksinc.usersService.exception.InvalidDataException;
import com.Drynksinc.usersService.model.Follow;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.repository.FollowRepository;
import com.Drynksinc.usersService.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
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



}
