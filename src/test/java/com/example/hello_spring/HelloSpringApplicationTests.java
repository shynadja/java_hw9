package com.example.hello_spring;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfiguration;
// import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfiguration
@Transactional
class HelloSpringApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getMessagesEndpointReturnsPaginatedData() throws Exception {
        mockMvc.perform(get("/messages?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].authorId", is(notNullValue())))
                .andExpect(jsonPath("$[0].content", is(notNullValue())));
    }

    @Test
    void postMessagesEndpointCreatesNewMessage() throws Exception {
        String jsonPayload = "{\"content\": \"New message via POST\", \"authorId\": 1}";
        
        mockMvc.perform(post("/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(notNullValue())))
                .andExpect(jsonPath("$.authorId", is(1)))
                .andExpect(jsonPath("$.content", is("New message via POST")));
    }

    @Test
    void batchCreateMessagesEndpointWorks() throws Exception {
        String jsonPayload = """
            [
                {"content": "First batch message", "authorId": 1},
                {"content": "Second batch message", "authorId": 2}
            ]
            """;
        
        mockMvc.perform(post("/messages/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void getMessageByIdReturns404ForNonExistentMessage() throws Exception {
        mockMvc.perform(get("/messages/999"))
                .andExpect(status().isNotFound());
    }
}