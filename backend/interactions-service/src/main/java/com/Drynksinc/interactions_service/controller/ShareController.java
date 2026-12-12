package com.Drynksinc.interactions_service.controller;

import com.Drynksinc.interactions_service.dto.ShareRequest;
import com.Drynksinc.interactions_service.dto.ShareResponse;
import com.Drynksinc.interactions_service.security.AuthUser;
import com.Drynksinc.interactions_service.security.JwtService;
import com.Drynksinc.interactions_service.service.ShareService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/shares")
public class ShareController {

    private final ShareService shareService;
    private final JwtService jwtService;

    public ShareController(ShareService shareService, JwtService jwtService) {
        this.shareService = shareService;
        this.jwtService = jwtService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShareResponse share(
            @Valid @RequestBody ShareRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        AuthUser user = requireAuth(authHeader);
        return shareService.share(request, user);
    }

    @GetMapping("/inbox")
    public List<ShareResponse> getInbox(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        AuthUser user = requireAuth(authHeader);
        return shareService.getInbox(user);
    }

    private AuthUser requireAuth(String authHeader) {
        return jwtService.parse(authHeader)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticação necessária"));
    }
}