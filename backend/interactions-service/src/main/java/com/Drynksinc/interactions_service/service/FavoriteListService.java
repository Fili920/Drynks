package com.Drynksinc.interactions_service.service;

import com.Drynksinc.interactions_service.dto.AddItemRequest;
import com.Drynksinc.interactions_service.dto.FavoriteListRequest;
import com.Drynksinc.interactions_service.dto.FavoriteListResponse;
import com.Drynksinc.interactions_service.model.FavoriteList;
import com.Drynksinc.interactions_service.model.FavoriteListItem;
import com.Drynksinc.interactions_service.repository.FavoriteListItemRepository;
import com.Drynksinc.interactions_service.repository.FavoriteListRepository;
import com.Drynksinc.interactions_service.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FavoriteListService {

    private final FavoriteListRepository listRepository;
    private final FavoriteListItemRepository itemRepository;

    public FavoriteListService(FavoriteListRepository listRepository,
                               FavoriteListItemRepository itemRepository) {
        this.listRepository = listRepository;
        this.itemRepository = itemRepository;
    }

    public List<FavoriteListResponse> getMyLists(AuthUser user) {
        return listRepository.findByUserIdOrderByCreatedAtDesc(user.id())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public FavoriteListResponse createList(FavoriteListRequest request, AuthUser user) {
        FavoriteList list = new FavoriteList();
        list.setUserId(user.id());
        list.setName(request.name().trim());

        FavoriteList saved = listRepository.save(list);
        return toResponse(saved);
    }

    @Transactional
    public void addItem(Long listId, AddItemRequest request, AuthUser user) {
        FavoriteList list = listRepository.findByIdAndUserId(listId, user.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lista não encontrada"));

        if (itemRepository.findByListIdAndDrinkId(listId, request.drinkId()).isPresent()) {
            return;
        }

        FavoriteListItem item = new FavoriteListItem();
        item.setListId(list.getId());
        item.setDrinkId(request.drinkId());
        itemRepository.save(item);
    }

    @Transactional
    public void removeItem(Long listId, Long drinkId, AuthUser user) {
        // Verifica se a lista pertence ao utilizador
        listRepository.findByIdAndUserId(listId, user.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lista não encontrada"));

        itemRepository.deleteByListIdAndDrinkId(listId, drinkId);
    }

    private FavoriteListResponse toResponse(FavoriteList list) {
        List<Long> drinkIds = itemRepository.findByListIdOrderByAddedAtDesc(list.getId())
                .stream()
                .map(FavoriteListItem::getDrinkId)
                .toList();
        return new FavoriteListResponse(
                list.getId(),
                list.getName(),
                list.getCreatedAt(),
                drinkIds
        );
    }
}