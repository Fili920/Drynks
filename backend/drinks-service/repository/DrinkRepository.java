package com.Drynksinc.drinks_service.repository;

import com.Drynksinc.drinks_service.model.Drink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface DrinkRepository
        extends JpaRepository<Drink, Long>, JpaSpecificationExecutor<Drink> {
}