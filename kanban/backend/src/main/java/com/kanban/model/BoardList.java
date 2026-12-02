package com.kanban.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "board_lists", indexes = @Index(columnList = "board_id"))
@Getter @Setter @NoArgsConstructor
public class BoardList {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private double position;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Board board;

    @OneToMany(mappedBy = "list", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<Card> cards = new ArrayList<>();
}
