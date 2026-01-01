package com.vocab.collector;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.vocab.collector.dto.VocabDto;
import com.vocab.collector.security.GoogleTokenVerifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class VocabFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GoogleTokenVerifier googleTokenVerifier;

    @BeforeEach
    void setup() throws Exception {
        // Mock Google Auth
        GoogleIdToken.Payload payload = new GoogleIdToken.Payload();
        payload.setSubject("test-sub");
        payload.setEmail("test@example.com");
        Mockito.when(googleTokenVerifier.verify(Mockito.anyString())).thenReturn(payload);
    }

    @Test
    void testFullFlow() throws Exception {
        // 1. Login
        String loginBody = "{\"idToken\": \"fake-token\"}";
        String response = mockMvc.perform(post("/auth/google")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(response).get("accessToken").asText();

        // 2. Add Vocab
        VocabDto item = new VocabDto();
        item.setWord("hello");
        item.setSourceLang("en");
        item.setTargetLang("zh");

        String vocabResponse = mockMvc.perform(post("/v1/vocab")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(item)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.word").value("hello"))
                .andReturn().getResponse().getContentAsString();

        // 3. Sync (check it's there)
        mockMvc.perform(get("/v1/vocab")
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].word").value("hello"));
    }
}
