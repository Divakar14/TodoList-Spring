package com.example.todolistapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.todolistapi.TestDataFactory;
import com.example.todolistapi.dto.TodoCreateRequest;
import com.example.todolistapi.dto.TodoResponse;
import com.example.todolistapi.dto.TodoUpdateRequest;
import com.example.todolistapi.entity.AppUser;
import com.example.todolistapi.entity.Todo;
import com.example.todolistapi.exception.ForbiddenException;
import com.example.todolistapi.exception.InvalidCredentialsException;
import com.example.todolistapi.exception.ResourceNotFoundException;
import com.example.todolistapi.repository.TodoRepository;
import com.example.todolistapi.security.AuthenticationFacade;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    @Mock
    private TodoRepository todoRepository;

    @Mock
    private AuthenticationFacade authenticationFacade;

    @InjectMocks
    private TodoService todoService;

    private AppUser owner;
    private AppUser otherUser;

    @BeforeEach
    void setUp() {
        owner = TestDataFactory.user(1L, "Alice", "alice@example.com", "hashed");
        otherUser = TestDataFactory.user(2L, "Bob", "bob@example.com", "hashed");
    }

    @Test
    void createSavesTodoForAuthenticatedUser() {
        TodoCreateRequest request = new TodoCreateRequest();
        request.setTitle("Buy milk");
        request.setDescription("After work");

        when(authenticationFacade.getCurrentUser()).thenReturn(owner);
        when(todoRepository.save(any(Todo.class))).thenAnswer(invocation -> {
            Todo todo = invocation.getArgument(0);
            todo.setId(99L);
            return todo;
        });

        TodoResponse response = todoService.create(request);

        assertThat(response.getId()).isEqualTo(99L);
        assertThat(response.getTitle()).isEqualTo("Buy milk");
    }

    @Test
    void updateThrowsWhenNotAuthenticated() {
        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("Title");
        request.setDescription("Description");
        when(authenticationFacade.getCurrentUser()).thenThrow(new InvalidCredentialsException("Authentication required"));

        assertThatThrownBy(() -> todoService.update(1L, request))
            .isInstanceOf(InvalidCredentialsException.class)
            .hasMessage("Authentication required");
    }

    @Test
    void updateThrowsWhenTodoNotFound() {
        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("Title");
        request.setDescription("Description");
        when(authenticationFacade.getCurrentUser()).thenReturn(owner);
        when(todoRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.update(1L, request))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessage("Todo not found");
    }

    @Test
    void updateThrowsWhenUserDoesNotOwnTodo() {
        TodoUpdateRequest request = new TodoUpdateRequest();
        request.setTitle("Title");
        request.setDescription("Description");
        Todo todo = TestDataFactory.todo(1L, "Buy milk", "After work", false, otherUser);
        when(authenticationFacade.getCurrentUser()).thenReturn(owner);
        when(todoRepository.findById(1L)).thenReturn(Optional.of(todo));

        assertThatThrownBy(() -> todoService.update(1L, request))
            .isInstanceOf(ForbiddenException.class)
            .hasMessage("You do not have access to this todo");
    }

    @Test
    void deleteThrowsWhenUserDoesNotOwnTodo() {
        Todo todo = TestDataFactory.todo(1L, "Buy milk", "After work", false, otherUser);
        when(authenticationFacade.getCurrentUser()).thenReturn(owner);
        when(todoRepository.findById(1L)).thenReturn(Optional.of(todo));

        assertThatThrownBy(() -> todoService.delete(1L))
            .isInstanceOf(ForbiddenException.class)
            .hasMessage("You do not have access to this todo");
    }

    @Test
    void deleteRemovesOwnedTodo() {
        Todo todo = TestDataFactory.todo(1L, "Buy milk", "After work", false, owner);
        when(authenticationFacade.getCurrentUser()).thenReturn(owner);
        when(todoRepository.findById(1L)).thenReturn(Optional.of(todo));

        todoService.delete(1L);

        verify(todoRepository).delete(todo);
    }
}
