package com.Drynksinc.interactions_service.service;

import com.Drynksinc.interactions_service.dto.CommentRequest;
import com.Drynksinc.interactions_service.dto.CommentResponse;
import com.Drynksinc.interactions_service.model.Comment;
import com.Drynksinc.interactions_service.repository.CommentRepository;
import com.Drynksinc.interactions_service.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CommentService {

    private final CommentRepository commentRepository;

    public CommentService(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    public List<CommentResponse> getComments(Long drinkId) {
        return commentRepository.findByDrinkIdOrderByCreatedAtDesc(drinkId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public CommentResponse addComment(Long drinkId, CommentRequest request, AuthUser user) {
        Comment comment = new Comment();
        comment.setDrinkId(drinkId);
        comment.setUserId(user.id());
        comment.setUsername(user.username());
        comment.setText(request.text().trim());

        Comment saved = commentRepository.save(comment);
        return toResponse(saved);
    }

    private CommentResponse toResponse(Comment c) {
        return new CommentResponse(
                c.getId(),
                c.getDrinkId(),
                c.getUserId(),
                c.getUsername(),
                c.getText(),
                c.getCreatedAt()
        );
    }
}