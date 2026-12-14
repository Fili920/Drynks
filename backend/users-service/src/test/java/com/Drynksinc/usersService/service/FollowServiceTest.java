package com.Drynksinc.usersService.service;

import com.Drynksinc.usersService.model.Follow;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.exception.ConflictException;
import com.Drynksinc.usersService.exception.InvalidDataException;
import com.Drynksinc.usersService.exception.UserNotFoundException;
import com.Drynksinc.usersService.repository.FollowRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    @Mock
    private FollowRepository followRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private FollowService followService;

    @Test
    void follow_DeveLancarInvalidDataException_QuandoSegueASiProprio() {
        assertThrows(InvalidDataException.class, () -> followService.follow(1L, 1L));
        verify(followRepository, never()).save(any());
    }

    @Test
    void follow_DeveLancarConflictException_QuandoJaSegueOUtilizador() {
        when(followRepository.existsByFollowerIdAndFollowingId(1L, 2L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> followService.follow(1L, 2L));
        verify(followRepository, never()).save(any());
    }

    @Test
    void follow_DeveLancarUserNotFoundException_QuandoUtilizadorAlvoNaoExiste() {
        User follower = new User();
        follower.setId(1L);

        when(followRepository.existsByFollowerIdAndFollowingId(1L, 99L)).thenReturn(false);
        when(userService.findByID(1L)).thenReturn(follower);
        when(userService.findByID(99L)).thenThrow(new UserNotFoundException("Utilizador não encontrado"));

        assertThrows(UserNotFoundException.class, () -> followService.follow(1L, 99L));
        verify(followRepository, never()).save(any());
    }

    @Test
    void follow_DeveGuardarRelacao_QuandoDadosSaoValidos() throws Exception {
        User follower = new User();
        follower.setId(1L);
        User following = new User();
        following.setId(2L);

        when(followRepository.existsByFollowerIdAndFollowingId(1L, 2L)).thenReturn(false);
        when(userService.findByID(1L)).thenReturn(follower);
        when(userService.findByID(2L)).thenReturn(following);

        followService.follow(1L, 2L);

        verify(followRepository, times(1)).save(any(Follow.class));
    }

    @Test
    void unfollow_DeveApagarRelacao_QuandoExiste() throws Exception {
        Follow follow = new Follow();
        when(followRepository.findByFollowerIdAndFollowingId(1L, 2L))
                .thenReturn(Optional.of(follow));

        followService.unfollow(1L, 2L);

        verify(followRepository, times(1)).delete(follow);
    }
}