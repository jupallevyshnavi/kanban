package com.kanban.service;

import com.kanban.model.*;
import com.kanban.repo.*;
import com.kanban.web.Dtos.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BoardService {
    private static final double GAP = 1000.0;

    private final UserRepository users;
    private final BoardRepository boards;
    private final BoardListRepository lists;
    private final CardRepository cards;
    private final SimpMessagingTemplate ws;

    // ---------- boards ----------
    @Transactional(readOnly = true)
    public List<BoardSummary> myBoards(String email) {
        return boards.findByMembersEmail(email).stream()
                .map(b -> new BoardSummary(b.getId(), b.getName())).toList();
    }

    public BoardSummary createBoard(String email, String name) {
        User owner = users.findByEmail(email).orElseThrow(() -> status(HttpStatus.UNAUTHORIZED, "Unknown user"));
        Board b = new Board();
        b.setName(name);
        b.setOwner(owner);
        b.getMembers().add(owner);
        boards.save(b);
        return new BoardSummary(b.getId(), b.getName());
    }

    @Transactional(readOnly = true)
    public BoardDto getBoard(Long boardId, String email) {
        Board b = requireMember(boardId, email);
        return new BoardDto(b.getId(), b.getName(),
                b.getMembers().stream().map(User::getEmail).sorted().toList(),
                b.getLists().stream().map(l -> new ListDto(l.getId(), l.getTitle(), l.getPosition(),
                        l.getCards().stream()
                                .map(c -> new CardDto(c.getId(), c.getTitle(), c.getDescription(), c.getPosition()))
                                .toList())).toList());
    }

    public void addMember(Long boardId, String email, String memberEmail) {
        Board b = requireMember(boardId, email);
        User u = users.findByEmail(memberEmail.toLowerCase())
                .orElseThrow(() -> status(HttpStatus.NOT_FOUND, "No user with that email"));
        b.getMembers().add(u);
        notifyAfterCommit(boardId);
    }

    // ---------- lists ----------
    public void addList(Long boardId, String email, String title) {
        Board b = requireMember(boardId, email);
        BoardList l = new BoardList();
        l.setTitle(title);
        l.setBoard(b);
        l.setPosition(b.getLists().isEmpty() ? GAP : b.getLists().get(b.getLists().size() - 1).getPosition() + GAP);
        b.getLists().add(l);
        lists.save(l);
        notifyAfterCommit(boardId);
    }

    public void deleteList(Long listId, String email) {
        BoardList l = findList(listId);
        Board b = requireMember(l.getBoard().getId(), email);
        b.getLists().remove(l);
        notifyAfterCommit(b.getId());
    }

    // ---------- cards ----------
    public void addCard(Long listId, String email, String title) {
        BoardList l = findList(listId);
        requireMember(l.getBoard().getId(), email);
        Card c = new Card();
        c.setTitle(title);
        c.setList(l);
        c.setPosition(l.getCards().isEmpty() ? GAP : l.getCards().get(l.getCards().size() - 1).getPosition() + GAP);
        l.getCards().add(c);
        cards.save(c);
        notifyAfterCommit(l.getBoard().getId());
    }

    public void updateCard(Long cardId, String email, CardUpdateRequest req) {
        Card c = findCard(cardId);
        Long boardId = c.getList().getBoard().getId();
        requireMember(boardId, email);
        c.setTitle(req.title());
        c.setDescription(req.description());
        notifyAfterCommit(boardId);
    }

    public void deleteCard(Long cardId, String email) {
        Card c = findCard(cardId);
        Long boardId = c.getList().getBoard().getId();
        requireMember(boardId, email);
        c.getList().getCards().remove(c);
        notifyAfterCommit(boardId);
    }

    public void moveCard(Long cardId, String email, MoveRequest req) {
        Card c = findCard(cardId);
        Long boardId = c.getList().getBoard().getId();
        requireMember(boardId, email);
        BoardList target = findList(req.listId());
        if (!target.getBoard().getId().equals(boardId)) {
            throw status(HttpStatus.BAD_REQUEST, "Cannot move a card to another board");
        }
        // Only update the owning side; touching the orphanRemoval collections here would delete the card.
        c.setList(target);
        c.setPosition(req.position());
        notifyAfterCommit(boardId);
    }

    // ---------- helpers ----------
    private Board requireMember(Long boardId, String email) {
        Board b = boards.findById(boardId).orElseThrow(() -> status(HttpStatus.NOT_FOUND, "Board not found"));
        if (b.getMembers().stream().noneMatch(u -> u.getEmail().equals(email))) {
            throw status(HttpStatus.FORBIDDEN, "You are not a member of this board");
        }
        return b;
    }

    private BoardList findList(Long id) {
        return lists.findById(id).orElseThrow(() -> status(HttpStatus.NOT_FOUND, "List not found"));
    }

    private Card findCard(Long id) {
        return cards.findById(id).orElseThrow(() -> status(HttpStatus.NOT_FOUND, "Card not found"));
    }

    private ResponseStatusException status(HttpStatus s, String msg) {
        return new ResponseStatusException(s, msg);
    }

    /** Tell every client on the board to refresh, but only once the DB transaction has committed. */
    private void notifyAfterCommit(Long boardId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() {
                ws.convertAndSend("/topic/boards/" + boardId, "changed");
            }
        });
    }
}
