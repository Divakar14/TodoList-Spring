package com.example.todolistapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.todolistapi.entity.AppUser;
import com.example.todolistapi.entity.Todo;
import com.example.todolistapi.repository.TodoRepository;
import com.example.todolistapi.repository.UserRepository;
import com.example.todolistapi.security.JwtService;
import com.example.todolistapi.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TodoControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TodoRepository todoRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private AppUser owner;
    private AppUser otherUser;
    private String ownerToken;

    @BeforeEach
    void setUp() {
        todoRepository.deleteAll();
        userRepository.deleteAll();
        owner = userRepository.save(TestDataFactory.user(null, "Alice", "alice@example.com", passwordEncoder.encode("password123")));
        otherUser = userRepository.save(TestDataFactory.user(null, "Bob", "bob@example.com", passwordEncoder.encode("password123")));
        ownerToken = jwtService.generateAccessToken(UserPrincipal.fromUser(owner));
    }

    @Test
    void createTodoRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/todos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Buy milk",
                    "description", "After work"
                ))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Unauthorized"));
    }

    @Test
    void createTodoReturnsCreatedForAuthenticatedUser() throws Exception {
        mockMvc.perform(post("/todos")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Buy milk",
                    "description", "After work"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.title").value("Buy milk"))
            .andExpect(jsonPath("$.completed").value(false));
    }

    @Test
    void updateTodoReturnsForbiddenWhenTodoBelongsToAnotherUser() throws Exception {
        Todo todo = todoRepository.save(TestDataFactory.todo(null, "Other", "Other description", false, otherUser));

        mockMvc.perform(put("/todos/{id}", todo.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Updated",
                    "description", "Updated description",
                    "completed", true
                ))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("You do not have access to this todo"));
    }

    @Test
    void updateTodoReturnsNotFoundWhenTodoMissing() throws Exception {
        mockMvc.perform(put("/todos/{id}", 999L)
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Updated",
                    "description", "Updated description",
                    "completed", true
                ))))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message").value("Todo not found"));
    }

    @Test
    void updateTodoReturnsUpdatedTodoForOwner() throws Exception {
        Todo todo = todoRepository.save(TestDataFactory.todo(null, "Title", "Description", false, owner));

        mockMvc.perform(put("/todos/{id}", todo.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Updated",
                    "description", "Updated description",
                    "completed", true
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("Updated"))
            .andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    void deleteTodoReturnsNoContentForOwner() throws Exception {
        Todo todo = todoRepository.save(TestDataFactory.todo(null, "Title", "Description", false, owner));

        mockMvc.perform(delete("/todos/{id}", todo.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerToken)))
            .andExpect(status().isNoContent());
    }

    @Test
    void deleteTodoReturnsForbiddenWhenTodoBelongsToAnotherUser() throws Exception {
        Todo todo = todoRepository.save(TestDataFactory.todo(null, "Title", "Description", false, otherUser));

        mockMvc.perform(delete("/todos/{id}", todo.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerToken)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.message").value("You do not have access to this todo"));
    }

    @Test
    void getTodosReturnsOnlyAuthenticatedUsersTodosWithPaginationAndFilter() throws Exception {
        todoRepository.save(TestDataFactory.todo(null, "Done", "Complete", true, owner));
        todoRepository.save(TestDataFactory.todo(null, "Pending", "Incomplete", false, owner));
        todoRepository.save(TestDataFactory.todo(null, "Other", "Other user", true, otherUser));

        mockMvc.perform(get("/todos")
                .header(HttpHeaders.AUTHORIZATION, bearer(ownerToken))
                .param("page", "1")
                .param("limit", "10")
                .param("completed", "true")
                .param("sortBy", "createdAt")
                .param("sortDir", "desc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page").value(1))
            .andExpect(jsonPath("$.limit").value(10))
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].title").value("Done"));
    }

    @Test
    void getTodosReturnsUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/todos"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Unauthorized"));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
