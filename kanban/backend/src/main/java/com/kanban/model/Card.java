package com.kanban.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cards", indexes = @Index(columnList = "list_id"))
@Getter @Setter @NoArgsConstructor
public class Card {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    /** Fractional position: a moved card gets the midpoint of its neighbours, so no other rows are rewritten. */
    private double position;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private BoardList list;
}
