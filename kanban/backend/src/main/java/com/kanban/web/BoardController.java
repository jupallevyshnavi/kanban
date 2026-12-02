package com.kanban.web;

import com.kanban.service.BoardService;
import com.kanban.web.Dtos.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BoardController {
    private final BoardService service;

    @GetMapping("/boards")
    public List<BoardSummary> myBoards(Authentication auth) {
        return service.myBoards(auth.getName());
    }

    @PostMapping("/boards")
    @ResponseStatus(HttpStatus.CREATED)
    public BoardSummary createBoard(Authentication auth, @Valid @RequestBody TitleRequest req) {
        return service.createBoard(auth.getName(), req.title());
    }

    @GetMapping("/boards/{id}")
    public BoardDto getBoard(Authentication auth, @PathVariable Long id) {
        return service.getBoard(id, auth.getName());
    }

    @PostMapping("/boards/{id}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addMember(Authentication auth, @PathVariable Long id, @Valid @RequestBody MemberRequest req) {
        service.addMember(id, auth.getName(), req.email());
    }

    @PostMapping("/boards/{id}/lists")
    @ResponseStatus(HttpStatus.CREATED)
    public void addList(Authentication auth, @PathVariable Long id, @Valid @RequestBody TitleRequest req) {
        service.addList(id, auth.getName(), req.title());
    }

    @DeleteMapping("/lists/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteList(Authentication auth, @PathVariable Long id) {
        service.deleteList(id, auth.getName());
    }

    @PostMapping("/lists/{id}/cards")
    @ResponseStatus(HttpStatus.CREATED)
    public void addCard(Authentication auth, @PathVariable Long id, @Valid @RequestBody TitleRequest req) {
        service.addCard(id, auth.getName(), req.title());
    }

    @PutMapping("/cards/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateCard(Authentication auth, @PathVariable Long id, @Valid @RequestBody CardUpdateRequest req) {
        service.updateCard(id, auth.getName(), req);
    }

    @PutMapping("/cards/{id}/move")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moveCard(Authentication auth, @PathVariable Long id, @Valid @RequestBody MoveRequest req) {
        service.moveCard(id, auth.getName(), req);
    }

    @DeleteMapping("/cards/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCard(Authentication auth, @PathVariable Long id) {
        service.deleteCard(id, auth.getName());
    }
}
