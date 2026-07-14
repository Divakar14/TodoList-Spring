package com.example.todolistapi.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.todolistapi.entity.AppUser;
import com.example.todolistapi.entity.Todo;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    Page<Todo> findByUser(AppUser user, Pageable pageable);

    Page<Todo> findByUserAndCompleted(AppUser user, boolean completed, Pageable pageable);
}
