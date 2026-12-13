package com.Drynksinc.interactions_service.controller;

import com.Drynksinc.interactions_service.dto.AddItemRequest;
import com.Drynksinc.interactions_service.dto.FavoriteListRequest;
import com.Drynksinc.interactions_service.dto.FavoriteListResponse;
import com.Drynksinc.interactions_service.security.AuthUser;
import com.Drynksinc.interactions_service.security.JwtService;
import com.Drynksinc.interactions_service.service.FavoriteListService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/lists")
public class FavoriteListController {

    private final FavoriteListService listService;
    private final JwtService jwtService;

    public FavoriteListController(FavoriteListService listService, JwtService jwtService) {
        this.listService = listService;
        this.jwtService = jwtService;
    }

    @GetMapping
    public List<FavoriteListResponse> getMyLists(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        AuthUser user = requireAuth(authHeader);
        return listService.getMyLists(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FavoriteListResponse createList(
            @Valid @RequestBody FavoriteListRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        AuthUser user = requireAuth(authHeader);
        return listService.createList(request, user);
    }

    @PostMapping("/{listId}/items")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addItem(
            @PathVariable Long listId,
            @Valid @RequestBody AddItemRequest request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        AuthUser user = requireAuth(authHeader);
        listService.addItem(listId, request, user);
    }

    @DeleteMapping("/{listId}/items/{drinkId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(
            @PathVariable Long listId,
            @PathVariable Long drinkId,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        AuthUser user = requireAuth(authHeader);
        listService.removeItem(listId, drinkId, user);
    }

    private AuthUser requireAuth(String authHeader) {
        return jwtService.parse(authHeader)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Autenticação necessária"));
    }
}