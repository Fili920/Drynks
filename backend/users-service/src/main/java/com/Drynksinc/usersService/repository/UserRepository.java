package com.Drynksinc.usersService.repository;

import com.Drynksinc.usersService.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    List<User> findTop50ByUsernameContainingIgnoreCaseOrderByUsernameAsc(String term);

    List<User> findTop50ByUsernameContainingIgnoreCase(String username);

}
