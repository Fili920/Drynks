package com.Drynksinc.drinks_service.repository;

import com.Drynksinc.drinks_service.model.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import java.time.Instant;
import java.util.*;

public class DrinkSpecs {

    public static Specification<Drink> filter(Category category, String search,
                                              List<Long> authorIds, Instant since, boolean includeAlcoholic) {

        return (root, query, cb) -> {
            List<Predicate> conditions = new ArrayList<>();

            if (category != null)
                conditions.add(cb.equal(root.get("category"), category));
            if (search != null && !search.isBlank()) {
                String escapedSearch = search.trim().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\")
                        .replace("%", "\\%")
                        .replace("_", "\\_");
                String pattern = "%" + escapedSearch + "%";
                conditions.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("authorUsername")), pattern, '\\'),
                        cb.like(cb.lower(root.get("ingredients")), pattern, '\\')));
            }
            if (authorIds != null && !authorIds.isEmpty())
                conditions.add(root.get("authorId").in(authorIds));
            if (since != null)
                conditions.add(cb.greaterThan(root.get("createdAt"), since));
            if (!includeAlcoholic)
                conditions.add(cb.isFalse(root.get("alcoholic")));

            return cb.and(conditions.toArray(new Predicate[0]));
        };
    }
}