package com.example.hello_spring.controller;

import com.example.hello_spring.dto.CreateMessageRequest;
import com.example.hello_spring.dto.MessageResponse;
import com.example.hello_spring.model.Message;
import com.example.hello_spring.service.MessageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/messages")
public class MessageController {
    
    private final MessageService service;

    public MessageController(MessageService service) {
        this.service = service;
    }

    // Основной endpoint - использует оптимизированный запрос
    @GetMapping
    public List<MessageResponse> getMessages(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<Message> messages = service.getLatestMessages(page, size);
        return messages.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public MessageResponse getMessage(@PathVariable Long id) {
        try {
            Message message = service.getMessageById(id);
            return convertToResponse(message);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found");
        }
    }

    // Демонстрационные endpoints
    @GetMapping("/optimized")
    public List<MessageResponse> getMessagesOptimized() {
        List<Message> messages = service.getLatestMessagesOptimized();
        return messages.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @GetMapping("/nplus1")
    public List<MessageResponse> getMessagesNPlus1() {
        List<Message> messages = service.getLatestMessagesNPlus1();
        return messages.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse createMessage(@RequestBody CreateMessageRequest request) {
        String username = (request.username() == null || request.username().trim().isEmpty())
                ? "Anonymous"
                : request.username();
        
        Message message = service.saveMessage(request.content(), username);
        return convertToResponse(message);
    }

    // Демонстрация LazyInitializationException
    @GetMapping("/fail/{id}")
    public ResponseEntity<?> getMessageToFail(@PathVariable Long id) {
        try {
            Message message = service.getMessageToFail(id);
            // Попытка сериализации вызовет LazyInitializationException
            return ResponseEntity.ok(message);
        } catch (Exception e) {
            String errorMsg = "Ошибка! Проверьте консоль. Вероятно, LazyInitializationException (Proxy Exception), " +
                    "потому что вы пытаетесь получить LAZY-поле вне транзакции. " +
                    "Для решения: поместите метод getMessageToFail в @Transactional или используйте DTO.";
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(errorMsg);
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMessage(@PathVariable Long id) {
        service.deleteMessage(id);
    }

    // Вспомогательный метод для конвертации в DTO
    private MessageResponse convertToResponse(Message message) {
        return new MessageResponse(
                message.getId(),
                message.getContent(),
                message.getAuthor() != null ? message.getAuthor().getUsername() : "Unknown",
                message.getCreatedAt()
        );
    }
}