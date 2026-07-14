package com.example.todolistapi.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.todolistapi.dto.TodoCreateRequest;
import com.example.todolistapi.dto.TodoPageResponse;
import com.example.todolistapi.dto.TodoResponse;
import com.example.todolistapi.dto.TodoUpdateRequest;
import com.example.todolistapi.entity.AppUser;
import com.example.todolistapi.entity.Todo;
import com.example.todolistapi.exception.ForbiddenException;
import com.example.todolistapi.exception.ResourceNotFoundException;
import com.example.todolistapi.repository.TodoRepository;
import com.example.todolistapi.security.AuthenticationFacade;

@Service
public class TodoService {

    private final TodoRepository todoRepository;
    private final AuthenticationFacade authenticationFacade;

    public TodoService(TodoRepository todoRepository, AuthenticationFacade authenticationFacade) {
        this.todoRepository = todoRepository;
        this.authenticationFacade = authenticationFacade;
    }

    @Transactional
    public TodoResponse create(TodoCreateRequest request) {
        AppUser user = authenticationFacade.getCurrentUser();
        Todo todo = new Todo();
        todo.setTitle(request.getTitle());
        todo.setDescription(request.getDescription());
        todo.setCompleted(false);
        todo.setUser(user);
        return toResponse(todoRepository.save(todo));
    }

    @Transactional
    public TodoResponse update(Long id, TodoUpdateRequest request) {
        AppUser currentUser = authenticationFacade.getCurrentUser();
        Todo todo = todoRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Todo not found"));
        ensureOwnership(todo, currentUser);
        todo.setTitle(request.getTitle());
        todo.setDescription(request.getDescription());
        if (request.getCompleted() != null) {
            todo.setCompleted(request.getCompleted());
        }
        return toResponse(todoRepository.save(todo));
    }

    @Transactional
    public void delete(Long id) {
        AppUser currentUser = authenticationFacade.getCurrentUser();
        Todo todo = todoRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Todo not found"));
        ensureOwnership(todo, currentUser);
        todoRepository.delete(todo);
    }

    @Transactional(readOnly = true)
    public TodoPageResponse getTodos(int page, int limit, Boolean completed, String sortBy, String sortDir) {
        AppUser currentUser = authenticationFacade.getCurrentUser();
        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortBy);
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), limit, sort);

        Page<Todo> todoPage = completed == null
            ? todoRepository.findByUser(currentUser, pageable)
            : todoRepository.findByUserAndCompleted(currentUser, completed, pageable);

        List<TodoResponse> data = todoPage.getContent().stream().map(this::toResponse).toList();
        return new TodoPageResponse(data, page, limit, todoPage.getTotalElements());
    }

    private void ensureOwnership(Todo todo, AppUser currentUser) {
        if (!todo.getUser().getId().equals(currentUser.getId())) {
            throw new ForbiddenException("You do not have access to this todo");
        }
    }

    private TodoResponse toResponse(Todo todo) {
        return new TodoResponse(todo.getId(), todo.getTitle(), todo.getDescription(), todo.isCompleted());
    }
}
