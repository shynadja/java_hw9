package com.example.hello_spring.service;

import com.example.hello_spring.model.Message;
import com.example.hello_spring.model.User;
import com.example.hello_spring.repository.MessageRepository;
import com.example.hello_spring.repository.UserRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MessageService {
    
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final Counter messagesCreatedCounter;
    private final Timer messageCreationTimer;

    public MessageService(MessageRepository messageRepository, 
                         UserRepository userRepository,
                         MeterRegistry meterRegistry) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        
        // Инициализация метрик
        this.messagesCreatedCounter = Counter.builder("messages_created_total")
                .description("Total number of messages created")
                .register(meterRegistry);
                
        this.messageCreationTimer = Timer.builder("message_creation_duration")
                .description("Time taken to create a message")
                .register(meterRegistry);
                
        initializeSampleData();
    }

    @Transactional
    private void initializeSampleData() {
        // Создание пользователей
        User user1 = userRepository.save(new User("alice", "alice@example.com"));
        User user2 = userRepository.save(new User("bob", "bob@example.com"));
       
        // Создание сообщений
        messageRepository.save(new Message("Hello, JPA and Hibernate!", user1));
        messageRepository.save(new Message("This uses Spring Data JPA interface.", user2));
        messageRepository.save(new Message("Relationships are now managed by ORM.", user1));

        // Увеличиваем счетчик для тестовых данных
        messagesCreatedCounter.increment(3);
    }

    @Transactional
    public Message saveMessage(String content, String username) {
        return messageCreationTimer.record(() -> {
            User author = userRepository.findByUsername(username)
                    .orElseGet(() -> {
                        User newUser = new User(username, username + "@example.com");
                        return userRepository.save(newUser);
                    });

            Message message = new Message(content, author);
            Message savedMessage = messageRepository.save(message);
            
            // Инкрементируем счетчик при успешном сохранении
            messagesCreatedCounter.increment();
            
            return savedMessage;
        });
    }

    // Демонстрация проблемы N+1
    @Transactional
    public List<Message> getLatestMessagesNPlus1() {
        System.out.println("--- ЗАПРОС N+1 ---");
        List<Message> messages = messageRepository.findTop30ByOrderByCreatedAtDesc();

        // Принудительная загрузка автора - вызовет N дополнительных запросов
        messages.forEach(m -> {
            System.out.println("Loading author for message: " + m.getId());
            User author = m.getAuthor();
            System.out.println("Author: " + author.getUsername());
        });

        return messages;
    }

    // Решение проблемы N+1 с помощью JOIN FETCH
    @Transactional
    public List<Message> getLatestMessagesOptimized() {
        System.out.println("--- ОПТИМИЗИРОВАННЫЙ ЗАПРОС JOIN FETCH ---");
        return messageRepository.findLatestWithAuthors();
    }

    // Демонстрация LazyInitializationException
    public Message getMessageToFail(Long id) {
        return messageRepository.findById(id).orElseThrow();
    }

    // Методы для основного функционала
    @Transactional
    public List<Message> getLatestMessages(int page, int size) {
        validatePaginationParams(page, size);
        // Используем оптимизированный запрос по умолчанию
        return messageRepository.findLatestWithAuthors();
    }

    @Transactional
    public List<Message> getMessagesByAuthor(Long authorId, int page, int size) {
        validatePaginationParams(page, size);
        return messageRepository.findByAuthorIdWithAuthor(authorId);
    }

    @Transactional
    public Message getMessageById(Long id) {
        return messageRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found with id: " + id));
    }

    @Transactional
    public Message saveMessage(Message message) {
        return messageCreationTimer.record(() -> {
            if (message.getAuthor() == null || message.getAuthor().getId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Author is required");
            }
            
            User author = userRepository.findById(message.getAuthor().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, 
                    "Author not found with id: " + message.getAuthor().getId()));
            
            message.setAuthor(author);
            Message savedMessage = messageRepository.save(message);
            
            // Инкрементируем счетчик при успешном сохранении
            messagesCreatedCounter.increment();
            
            return savedMessage;
        });
    }

    @Transactional
    public void deleteMessage(Long id) {
        if (!messageRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found with id: " + id);
        }
        messageRepository.deleteById(id);
    }

    private void validatePaginationParams(int page, int size) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative");
        }
        if (size <= 0 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Size must be between 1 and 100");
        }
    }

    public Message createMessageFromObject(String content, Long authorId) {
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Author not found"));

        Message message = new Message(content, author);
        return saveMessage(message);
    }

    public List<Message> getAuthorMessages(Long authorId) {
        return getMessagesByAuthor(authorId, 0, 10);
    }
}