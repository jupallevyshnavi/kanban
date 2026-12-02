package com.kanban;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BoardApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String register(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"name\":\"Test\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("token").asText();
    }

    @Test
    void protectedEndpointsRejectAnonymousUsers() throws Exception {
        mvc.perform(get("/api/boards")).andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        register("dup@example.com");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"dup@example.com\",\"name\":\"X\",\"password\":\"secret123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void createBoardAddListAndCardAndMoveIt() throws Exception {
        String token = register("owner@example.com");

        String created = mvc.perform(post("/api/boards").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Sprint 1\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long boardId = json.readTree(created).get("id").asLong();

        for (String t : new String[]{"To do", "Done"}) {
            mvc.perform(post("/api/boards/" + boardId + "/lists").header("Authorization", token)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"" + t + "\"}"))
                    .andExpect(status().isCreated());
        }
        JsonNode lists = board(boardId, token).get("lists");
        long todo = lists.get(0).get("id").asLong();
        long done = lists.get(1).get("id").asLong();

        mvc.perform(post("/api/lists/" + todo + "/cards").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Write tests\"}"))
                .andExpect(status().isCreated());
        long cardId = board(boardId, token).get("lists").get(0).get("cards").get(0).get("id").asLong();

        mvc.perform(put("/api/cards/" + cardId + "/move").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"listId\":" + done + ",\"position\":500.0}"))
                .andExpect(status().isNoContent());

        JsonNode after = board(boardId, token).get("lists");
        assertEquals(0, after.get(0).get("cards").size());
        assertEquals(1, after.get(1).get("cards").size());
    }

    @Test
    void nonMembersCannotReadABoard() throws Exception {
        String owner = register("a@example.com");
        String stranger = register("b@example.com");
        String created = mvc.perform(post("/api/boards").header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Private\"}"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();
        mvc.perform(get("/api/boards/" + id).header("Authorization", stranger)).andExpect(status().isForbidden());
    }

    private JsonNode board(long id, String token) throws Exception {
        return json.readTree(mvc.perform(get("/api/boards/" + id).header("Authorization", token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
}
