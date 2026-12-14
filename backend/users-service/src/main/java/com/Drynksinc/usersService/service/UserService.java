package com.Drynksinc.usersService.service;

import com.Drynksinc.usersService.dto.UpdateProfileRequest;
import com.Drynksinc.usersService.dto.UserProfileResponse;
import com.Drynksinc.usersService.dto.UserSummaryResponse;
import com.Drynksinc.usersService.exception.InvalidDataException;
import com.Drynksinc.usersService.exception.UserAlreadyExistsException;
import com.Drynksinc.usersService.exception.UserNotFoundException;
import com.Drynksinc.usersService.model.User;
import com.Drynksinc.usersService.repository.FollowRepository;
import com.Drynksinc.usersService.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@AllArgsConstructor
public class UserService implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final FollowRepository followRepository;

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
                () -> new UserNotFoundException(String.format("Usuário com id '%s' não encontrado.", id)));

    }

    public List<UserSummaryResponse> searchUsers(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return userRepository.findTop50ByUsernameContainingIgnoreCase(query.trim())
                .stream()
                .map(user -> new UserSummaryResponse(
                        user.getId(),
                        user.getUsername(),
                        user.getProfilePictureUrl()
                ))
                .toList();
    }

    public Boolean existsByID(long id){
        return userRepository.existsById(id);
    }

    public UserProfileResponse getUserProfile(Long targetUserId, Long currentUserId) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new UsernameNotFoundException("Utilizador não encontrado"));

        long followersCount = followRepository.countByFollowingId(targetUserId);
        long followingCount = followRepository.countByFollowerId(targetUserId);

        boolean isFollowing = currentUserId != null
                && !currentUserId.equals(targetUserId)
                && followRepository.existsByFollowerIdAndFollowingId(currentUserId, targetUserId);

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

    /** Utilizadores cujo username contém o termo (sem distinguir maiúsculas), no máximo 50. */
    public List<UserSummaryResponse> search(String term) {
        if (term == null || term.isBlank()) return List.of();
        return userRepository.findTop50ByUsernameContainingIgnoreCaseOrderByUsernameAsc(term.trim())
                .stream()
                .map(u -> new UserSummaryResponse(u.getId(), u.getUsername(), u.getProfilePictureUrl()))
                .toList();
    }

    public User updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findByID(userId);
        user.setDescription(request.description());
        return userRepository.save(user);

    }

    public User updateProfilePicture(Long userId, MultipartFile file) throws InvalidDataException {

        if (file.isEmpty()) {
            throw new InvalidDataException("O ficheiro está vazio.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new InvalidDataException("Apenas ficheiros de imagem são permitidos.");
        }

        User user = findByID(userId);

        try {
            Path uploadDir = Paths.get("uploads/avatars");
            Files.createDirectories(uploadDir);

            String originalName = file.getOriginalFilename();
            String extension = (originalName != null && originalName.contains("."))
                    ? originalName.substring(originalName.lastIndexOf("."))
                    : ".jpg";

            String filename = UUID.randomUUID() + extension;
            Path filePath = uploadDir.resolve(filename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            user.setProfilePictureUrl("/uploads/avatars/" + filename);
            return userRepository.save(user);
        } catch (IOException e) {
            throw new RuntimeException("Erro ao guardar a imagem de perfil.", e);
        }


    }

}
