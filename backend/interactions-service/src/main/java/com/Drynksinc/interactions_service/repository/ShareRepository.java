package com.Drynksinc.interactions_service.repository;

import com.Drynksinc.interactions_service.model.Share;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShareRepository extends JpaRepository<Share, Long> {
    List<Share> findByToUserIdOrderByCreatedAtDesc(Long toUserId);
}