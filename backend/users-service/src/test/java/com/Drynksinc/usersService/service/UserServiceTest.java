package com.Drynksinc.usersService.service;

import com.Drynksinc.usersService.dto.UserSummaryResponse;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.exception.UserNotFoundException;
import com.Drynksinc.usersService.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void findByIDDeveDevolverUtilizadorQuandoIdExiste() {
        User user = new User();
        user.setId(1L);
        user.setUsername("joao_silva");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User result = userService.findByID(1L);

        assertEquals(1L, result.getId());
        assertEquals("joao_silva", result.getUsername());
    }

    @Test
    void findByIDDeveLancarUserNotFoundExceptionQuandoIdNaoExiste() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.findByID(99L));
    }

    @Test
    void searchUsersDeveDevolverListaVaziaQuandoQueryENull() {
        List<UserSummaryResponse> result = userService.searchUsers(null);

        assertTrue(result.isEmpty());
        verify(userRepository, never()).findTop50ByUsernameContainingIgnoreCase(any());
    }

    @Test
    void searchUsersDeveDevolverListaVaziaQuandoQueryEstaEmBranco() {
        List<UserSummaryResponse> result = userService.searchUsers("   ");

        assertTrue(result.isEmpty());
        verify(userRepository, never()).findTop50ByUsernameContainingIgnoreCase(any());
    }

    @Test
    void searchUsersDeveDevolverUtilizadoresMapeadosQuandoQueryEValida() {
        User user = new User();
        user.setId(1L);
        user.setUsername("joao_silva");
        user.setProfilePictureUrl("/images/profiles/user_1_avatar.jpg");

        when(userRepository.findTop50ByUsernameContainingIgnoreCase("joao"))
                .thenReturn(List.of(user));

        // Passa espaços nas pontas para validar também o .trim()
        List<UserSummaryResponse> result = userService.searchUsers("  joao  ");

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());
        assertEquals("joao_silva", result.get(0).username());
        verify(userRepository, times(1)).findTop50ByUsernameContainingIgnoreCase("joao");
    }
}