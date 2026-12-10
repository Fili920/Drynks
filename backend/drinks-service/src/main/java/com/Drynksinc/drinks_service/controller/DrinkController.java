package com.Drynksinc.drinks_service.controller;

import com.Drynksinc.drinks_service.dto.DrinkSummary;
import com.Drynksinc.drinks_service.dto.DrinkDetail;
import com.Drynksinc.drinks_service.model.Category;
import com.Drynksinc.drinks_service.model.Drink;
import com.Drynksinc.drinks_service.repository.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/drinks")
public class DrinkController {

    private final DrinkRepository repo;

    public DrinkController(DrinkRepository repo) { this.repo = repo; }

    @GetMapping
    public List<DrinkSummary> list(
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) List<Long> authorIds,
            @RequestParam(required = false) Instant since,
            @RequestParam(defaultValue = "date") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Sort order = switch (sort) {
            case "rating" -> Sort.by(Sort.Direction.DESC, "avgRating");
            case "views"  -> Sort.by(Sort.Direction.DESC, "viewCount");
            case "date"   -> Sort.by(Sort.Direction.DESC, "createdAt");
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid sort: " + sort);
        };

        if (page < 0 || size < 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page >= 0 e size >= 1.");

        Pageable pageable = PageRequest.of(page, Math.min(size, 50),
                order.and(Sort.by(Sort.Direction.DESC, "id")));

        boolean includeAlcoholic = false;   // TODO: true when the JWT has isAdult

        return repo.findAll(
                        DrinkSpecs.filter(category, search, authorIds, since, includeAlcoholic),
                        pageable)
                .map(DrinkSummary::from)
                .getContent();
    }

    @GetMapping("/{id}")
    public DrinkDetail detail(@PathVariable Long id) {
        Drink d = repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "A bebida não existe."));

        // alcohol rule: same 404 as "doesn't exist"
        if (d.isAlcoholic() && !canSeeAlcohol()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "A bebida não existe.");
        }

        repo.incrementViews(id);                 // only count views the user is allowed to make
        return DrinkDetail.from(repo.findById(id).orElseThrow());
    }

    private boolean canSeeAlcohol() {
        return false;   // TODO: replace with the JWT check.
    }
}