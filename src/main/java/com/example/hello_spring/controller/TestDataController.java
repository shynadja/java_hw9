package com.example.hello_spring.controller;

import com.example.hello_spring.service.MessageService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/test-data")
public class TestDataController {
    
    private final MessageService messageService;
    
    public TestDataController(MessageService messageService) {
        this.messageService = messageService;
    }
    
    @PostMapping("/bulk")
    public String createBulkTestData(@RequestParam(defaultValue = "100") int count) {
        for (int i = 1; i <= count; i++) {
            messageService.saveMessage("Test message " + i, "user" + (i % 10));
        }
        return "Created " + count + " test messages";
    }
}
