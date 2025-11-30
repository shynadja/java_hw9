package com.example.hello_spring.repository;

import com.example.hello_spring.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    // Оптимизированный запрос с JOIN FETCH для решения проблемы N+1
    @Query("SELECT m FROM Message m JOIN FETCH m.author ORDER BY m.createdAt DESC")
    List<Message> findLatestWithAuthors();

    // Метод, который может вызвать проблему N+1
    List<Message> findTop30ByOrderByCreatedAtDesc();

    // Решение проблемы N+1 с помощью соглашения об именовании
    @Query("SELECT m FROM Message m JOIN FETCH m.author WHERE m.author.id = :authorId ORDER BY m.createdAt DESC")
    List<Message> findByAuthorIdWithAuthor(Long authorId);

    // Пагинация с JOIN FETCH
    @Query("SELECT m FROM Message m JOIN FETCH m.author ORDER BY m.createdAt DESC")
    List<Message> findLatestMessagesWithAuthors();
}
