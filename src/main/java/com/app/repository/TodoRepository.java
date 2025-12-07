package com.app.repository;

import com.app.entity.Todo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/**
 * Todo Repository
 * ===============
 * Spring Data JPA repository for Todo entity.
 * Provides CRUD operations and custom query methods for database access.
 * 
 * Methods:
 * - All CRUD operations inherited from JpaRepository (save, delete, findAll, etc.)
 * - findById(Long id): Search todo by unique identifier
 * - findAll(): Retrieve all todos from database
 * 
 * The repository automatically handles transaction management and query generation.
 */
@Repository
public interface TodoRepository extends JpaRepository<Todo, Long> {

    /**
     * Find todo by its unique identifier
     * @param id The unique identifier of the todo
     * @return Optional containing the todo if found, empty otherwise
     */
    Optional<Todo> findById(Long id);

    /**
     * Retrieve all todos from the database
     * @return List of all todo items
     */
    List<Todo> findAll();
}
