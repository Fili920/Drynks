package com.Drynksinc.interactions_service.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "favorite_list_items", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"listId", "drinkId"})
})
public class FavoriteListItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long listId;

    @Column(nullable = false)
    private Long drinkId;

    @Column(nullable = false, updatable = false)
    private Instant addedAt;

    @PrePersist
    void onCreate() {
        addedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getListId() { return listId; }
    public void setListId(Long listId) { this.listId = listId; }

    public Long getDrinkId() { return drinkId; }
    public void setDrinkId(Long drinkId) { this.drinkId = drinkId; }

    public Instant getAddedAt() { return addedAt; }
    public void setAddedAt(Instant addedAt) { this.addedAt = addedAt; }
}