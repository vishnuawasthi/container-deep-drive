package com.app.service;

import com.app.dto.TodoDTO;
import com.app.entity.Todo;
import com.app.repository.TodoRepository;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Todo Service
 * ============
 * Business logic layer for Todo operations.
 * Handles all CRUD operations and search functionality.
 * 
 * Methods:
 * - createTodo(TodoDTO): Create a new todo
 * - updateTodo(Long id, TodoDTO): Update an existing todo
 * - deleteTodo(Long id): Delete a todo by ID
 * - getTodoById(Long id): Search todo by unique identifier
 * - getAllTodos(): Retrieve all todos
 * 
 * Provides logging for debugging and monitoring purposes.
 */
@Service
@Log4j2
public class TodoService {

    @Autowired
    private TodoRepository todoRepository;

    /**
     * Create a new todo item
     * @param todoDTO Data transfer object containing todo details
     * @return Created todo with generated ID
     */
    public TodoDTO createTodo(TodoDTO todoDTO) {
        log.debug("Creating new todo with title: {}", todoDTO.getTitle());
        
        Todo todo = new Todo();
        todo.setTitle(todoDTO.getTitle());
        todo.setDescription(todoDTO.getDescription());
        todo.setDueDate(todoDTO.getDueDate());
        
        Todo savedTodo = todoRepository.save(todo);
        log.info("Todo created successfully with ID: {}", savedTodo.getId());
        
        return convertToDTO(savedTodo);
    }

    /**
     * Update an existing todo item
     * @param id The ID of the todo to update
     * @param todoDTO Updated todo details
     * @return Updated todo
     * @throws RuntimeException if todo not found
     */
    public TodoDTO updateTodo(Long id, TodoDTO todoDTO) {
        log.debug("Updating todo with ID: {}", id);
        
        Optional<Todo> existingTodo = todoRepository.findById(id);
        if (existingTodo.isEmpty()) {
            log.error("Todo not found with ID: {}", id);
            throw new RuntimeException("Todo not found with ID: " + id);
        }

        Todo todo = existingTodo.get();
        if (todoDTO.getTitle() != null) {
            todo.setTitle(todoDTO.getTitle());
        }
        if (todoDTO.getDescription() != null) {
            todo.setDescription(todoDTO.getDescription());
        }
        if (todoDTO.getDueDate() != null) {
            todo.setDueDate(todoDTO.getDueDate());
        }
        if (todoDTO.getStatus() != null) {
            try {
                todo.setStatus(Todo.TodoStatus.valueOf(todoDTO.getStatus()));
            } catch (IllegalArgumentException e) {
                log.error("Invalid status: {}", todoDTO.getStatus());
                throw new RuntimeException("Invalid status: " + todoDTO.getStatus());
            }
        }

        Todo updatedTodo = todoRepository.save(todo);
        log.info("Todo updated successfully with ID: {}", id);
        
        return convertToDTO(updatedTodo);
    }

    /**
     * Delete a todo by its ID
     * @param id The ID of the todo to delete
     * @throws RuntimeException if todo not found
     */
    public void deleteTodo(Long id) {
        log.debug("Deleting todo with ID: {}", id);
        
        Optional<Todo> todo = todoRepository.findById(id);
        if (todo.isEmpty()) {
            log.error("Todo not found with ID: {}", id);
            throw new RuntimeException("Todo not found with ID: " + id);
        }

        todoRepository.deleteById(id);
        log.info("Todo deleted successfully with ID: {}", id);
    }

    /**
     * Retrieve a todo by its ID
     * @param id The ID of the todo to retrieve
     * @return TodoDTO containing the found todo
     * @throws RuntimeException if todo not found
     */
    public TodoDTO getTodoById(Long id) {
        log.debug("Fetching todo with ID: {}", id);
        
        Optional<Todo> todo = todoRepository.findById(id);
        if (todo.isEmpty()) {
            log.error("Todo not found with ID: {}", id);
            throw new RuntimeException("Todo not found with ID: " + id);
        }

        log.info("Todo retrieved successfully with ID: {}", id);
        return convertToDTO(todo.get());
    }

    /**
     * Retrieve all todos from the database
     * @return List of all todos as DTOs
     */
    public List<TodoDTO> getAllTodos() {
        log.debug("Fetching all todos");
        
        List<Todo> todos = todoRepository.findAll();
        log.info("Retrieved {} todos from database", todos.size());
        
        return todos.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * Convert Todo entity to TodoDTO
     * @param todo The todo entity to convert
     * @return TodoDTO representation of the todo
     */
    private TodoDTO convertToDTO(Todo todo) {
        TodoDTO dto = new TodoDTO();
        dto.setId(todo.getId());
        dto.setTitle(todo.getTitle());
        dto.setDescription(todo.getDescription());
        dto.setDueDate(todo.getDueDate());
        dto.setCreatedDate(todo.getCreatedDate());
        dto.setUpdatedDate(todo.getUpdatedDate());
        dto.setStatus(todo.getStatus() != null ? todo.getStatus().toString() : null);
        return dto;
    }
}
