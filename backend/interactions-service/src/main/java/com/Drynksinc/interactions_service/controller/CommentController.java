package com.Drynksinc.interactions_service.controller;

import com.Drynksinc.interactions_service.dto.CommentRequest;
import com.Drynksinc.interactions_service.dto.CommentResponse;
import com.Drynksinc.interactions_service.security.AuthUser;
import com.Drynksinc.interactions_service.security.JwtService;
import com.Drynksinc.interactions_service.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/drinks/{drinkId}/comments")
public class CommentController {

    private final CommentService commentService;
    private final JwtService jwtService;

    public CommentController(CommentService commentService, JwtService jwtService) {
        this.commentService = commentService;
        this.jwtService = jwtService;
    }

    @GetMapping
    public List<CommentResponse> getComments(@PathVariable Long drinkId) {
        return commentService.getComments(drinkId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(
            @PathVariable Long drinkId,
            @Valid @RequestBody CommentRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        AuthUser user = jwtService.parse(authHeader)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticação necessária"));

        return commentService.addComment(drinkId, request, user);
    }
}