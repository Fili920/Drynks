package com.Drynksinc.drinks_service.controller;

import com.Drynksinc.drinks_service.dto.DrinkSummary;
import com.Drynksinc.drinks_service.dto.DrinkDetail;
import com.Drynksinc.drinks_service.model.Category;
import com.Drynksinc.drinks_service.model.Drink;
import com.Drynksinc.drinks_service.storage.ImageStorage;
import com.Drynksinc.drinks_service.security.AuthUser;
import com.Drynksinc.drinks_service.security.JwtService;
import com.Drynksinc.drinks_service.repository.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.List;
import jakarta.validation.constraints.*;


@RestController
@RequestMapping("/drinks")
public class DrinkController {
    private final DrinkRepository repo;
    private final JwtService jwt;
    private final ImageStorage storage;
    public DrinkController(DrinkRepository repo, JwtService jwt, ImageStorage storage) {
        this.repo = repo; this.jwt = jwt; this.storage = storage;
    }

    @GetMapping
    public List<DrinkSummary> list(

            @RequestParam(required = false) Category category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) List<Long> authorIds,
            @RequestParam(required = false) Instant since,
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestParam(defaultValue = "date") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (authorIds != null && authorIds.isEmpty()) return List.of();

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

        boolean includeAlcoholic = jwt.parse(auth).map(AuthUser::isAdult).orElse(false);

        return repo.findAll(
                        DrinkSpecs.filter(category, search, authorIds, since, includeAlcoholic),
                        pageable)
                .map(DrinkSummary::from)
                .getContent();
    }

    @GetMapping("/{id}")
    public DrinkDetail detail(@PathVariable Long id,
                              @RequestHeader(value = "Authorization", required = false) String auth,
                              @RequestParam(defaultValue = "true") boolean countView) {
        Drink d = repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "A bebida não existe."));

        // alcohol rule: same 404 as "doesn't exist"
        boolean canSee = jwt.parse(auth).map(AuthUser::isAdult).orElse(false);
        if (d.isAlcoholic() && !canSee) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "A bebida não existe.");

        if (countView) repo.incrementViews(id);                 // only count views the user is allowed to make
        return DrinkDetail.from(repo.findById(id).orElseThrow());
    }



    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DrinkDetail create(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestParam("photo") MultipartFile photo,
            @RequestParam @NotBlank @Size(max = 100) String title,
            @RequestParam Category category,
            @RequestParam @NotBlank String ingredients,
            @RequestParam @NotBlank String steps,
            @RequestParam(defaultValue = "false") boolean alcoholic,
            @RequestParam(required = false) @Size(max = 500) String description,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude) {

        // 1. who is posting?
        AuthUser user = jwt.parse(auth).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token em falta ou inválido."));

        // 2. business rules
        if (alcoholic && !user.isAdult())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Menores não podem publicar bebidas com álcool.");
        if ((latitude == null) != (longitude == null)
                || (latitude != null && (Math.abs(latitude) > 90 || Math.abs(longitude) > 180)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Coordenadas inválidas.");

        // 3. save file, then row (undo the file if the DB fails)
        String file = storage.save(photo);
        try {
            Drink d = new Drink();
            d.setTitle(title.trim());
            d.setCategory(category);
            d.setIngredients(ingredients);
            d.setSteps(steps);
            d.setAlcoholic(alcoholic);
            d.setDescription(description);
            d.setLatitude(latitude);
            d.setLongitude(longitude);
            d.setImagePath(file);
            d.setAuthorId(user.id());           // from the token, never from the request
            d.setAuthorUsername(user.username());
            return DrinkDetail.from(repo.save(d));
        } catch (RuntimeException e) {
            storage.delete(file);
            throw e;
        }
    }
}