package com.example.todolistapi;

import com.example.todolistapi.entity.AppUser;
import com.example.todolistapi.entity.Todo;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static AppUser user(Long id, String name, String email, String password) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setPassword(password);
        return user;
    }

    public static Todo todo(Long id, String title, String description, boolean completed, AppUser user) {
        Todo todo = new Todo();
        todo.setId(id);
        todo.setTitle(title);
        todo.setDescription(description);
        todo.setCompleted(completed);
        todo.setUser(user);
        return todo;
    }
}
