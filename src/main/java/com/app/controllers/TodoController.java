package com.app.controllers;

import com.app.dto.TodoDTO;
import com.app.service.TodoService;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * Todo Controller
 * ===============
 * REST API endpoints for Todo operations.
 * Base URL: /api/todos
 * 
 * Endpoints:
 * - POST /api/todos - Create a new todo
 * - PUT /api/todos/{id} - Update an existing todo
 * - DELETE /api/todos/{id} - Delete a todo by ID
 * - GET /api/todos/{id} - Search todo by ID
 * - GET /api/todos - Retrieve all todos
 * 
 * All endpoints return appropriate HTTP status codes and response bodies.
 */
@RestController
@RequestMapping("/api/todos")
@Log4j2
public class TodoController {

    @Autowired
    private TodoService todoService;

    /**
     * Create a new todo item
     * Method: POST
     * URL: /api/todos
     * 
     * @param todoDTO Request body containing todo details (title, description, dueDate)
     * @return ResponseEntity containing created todo with HTTP 201 (CREATED)
     * 
     * Example Request:
     * {
     *     "title": "Complete project",
     *     "description": "Finish the Spring Boot project",
     *     "dueDate": "2025-12-31T18:00:00"
     * }
     */
    @PostMapping
    public ResponseEntity<TodoDTO> createTodo(@RequestBody TodoDTO todoDTO) {
        log.info("Received POST request to create todo with title: {}", todoDTO.getTitle());
        TodoDTO createdTodo = todoService.createTodo(todoDTO);
        return new ResponseEntity<>(createdTodo, HttpStatus.CREATED);
    }

    /**
     * Update an existing todo item
     * Method: PUT
     * URL: /api/todos/{id}
     * 
     * @param id Path variable containing the ID of the todo to update
     * @param todoDTO Request body containing updated todo details
     * @return ResponseEntity containing updated todo with HTTP 200 (OK)
     * @throws RuntimeException if todo not found
     * 
     * Example Request:
     * {
     *     "title": "Updated title",
     *     "status": "IN_PROGRESS"
     * }
     */
    @PutMapping("/{id}")
    public ResponseEntity<TodoDTO> updateTodo(@PathVariable Long id, @RequestBody TodoDTO todoDTO) {
        log.info("Received PUT request to update todo with ID: {}", id);
        TodoDTO updatedTodo = todoService.updateTodo(id, todoDTO);
        return new ResponseEntity<>(updatedTodo, HttpStatus.OK);
    }

    /**
     * Delete a todo item by its ID
     * Method: DELETE
     * URL: /api/todos/{id}
     * 
     * @param id Path variable containing the ID of the todo to delete
     * @return ResponseEntity with HTTP 204 (NO_CONTENT)
     * @throws RuntimeException if todo not found
     * 
     * Example Response: 204 No Content
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTodo(@PathVariable Long id) {
        log.info("Received DELETE request for todo with ID: {}", id);
        todoService.deleteTodo(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Retrieve a todo item by its ID
     * Method: GET
     * URL: /api/todos/{id}
     * 
     * @param id Path variable containing the ID of the todo to retrieve
     * @return ResponseEntity containing the found todo with HTTP 200 (OK)
     * @throws RuntimeException if todo not found
     * 
     * Example Response:
     * {
     *     "id": 1,
     *     "title": "Complete project",
     *     "description": "Finish the Spring Boot project",
     *     "dueDate": "2025-12-31T18:00:00",
     *     "createdDate": "2025-12-06T10:30:00",
     *     "updatedDate": "2025-12-06T10:30:00",
     *     "status": "CREATED"
     * }
     */
    @GetMapping("/{id}")
    public ResponseEntity<TodoDTO> getTodoById(@PathVariable Long id) {
        log.info("Received GET request to fetch todo with ID: {}", id);
        TodoDTO todo = todoService.getTodoById(id);
        return new ResponseEntity<>(todo, HttpStatus.OK);
    }

    /**
     * Retrieve all todo items
     * Method: GET
     * URL: /api/todos
     * 
     * @return ResponseEntity containing list of all todos with HTTP 200 (OK)
     * 
     * Example Response:
     * [
     *     {
     *         "id": 1,
     *         "title": "Complete project",
     *         "status": "CREATED",
     *         ...
     *     },
     *     {
     *         "id": 2,
     *         "title": "Review code",
     *         "status": "IN_PROGRESS",
     *         ...
     *     }
     * ]
     */
    @GetMapping
    public ResponseEntity<List<TodoDTO>> getAllTodos() {
        log.info("Received GET request to fetch all todos");
        List<TodoDTO> todos = todoService.getAllTodos();
        return new ResponseEntity<>(todos, HttpStatus.OK);
    }
}
