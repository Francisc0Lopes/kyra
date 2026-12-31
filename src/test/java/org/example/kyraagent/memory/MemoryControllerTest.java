package org.example.kyraagent.memory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MemoryController.class)
class MemoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MemoryService memoryService;

    @MockitoBean
    private MemoryEmbeddingBackfillService backfillService;

    @Test
    void shouldCreateMemory() throws Exception {

        given(memoryService.saveMemory("PROJECT", "Kyra project"))
                .willReturn(new Memory("PROJECT", "Kyra project"));

        mockMvc.perform(post("/api/memories")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "category": "PROJECT",
                                    "content": "Kyra project"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("PROJECT"))
                .andExpect(jsonPath("$.content").value("Kyra project"));

        verify(memoryService).saveMemory("PROJECT", "Kyra project");
    }

    @Test
    void shouldReturnAllMemories() throws Exception {

        given(memoryService.getAllMemories())
                .willReturn(List.of(
                        new Memory("PROJECT", "Kyra project")
                ));

        mockMvc.perform(get("/api/memories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("PROJECT"))
                .andExpect(jsonPath("$[0].content").value("Kyra project"));
    }

    @Test
    void shouldReturnMemoryById() throws Exception {

        given(memoryService.getMemoryById(1L))
                .willReturn(new Memory("PROJECT", "Kyra project"));

        mockMvc.perform(get("/api/memories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("PROJECT"))
                .andExpect(jsonPath("$.content").value("Kyra project"));
    }

    @Test
    void shouldUpdateMemory() throws Exception {

        given(memoryService.updateMemory(1L, "Updated Kyra project"))
                .willReturn(new Memory("PROJECT", "Updated Kyra project"));

        mockMvc.perform(put("/api/memories/1")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                    "content": "Updated Kyra project"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Updated Kyra project"));

        verify(memoryService).updateMemory(1L, "Updated Kyra project");
    }

    @Test
    void shouldReturnMemoryHistory() throws Exception {

        given(memoryService.getMemoryHistory(1L))
                .willReturn(List.of());

        mockMvc.perform(get("/api/memories/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        verify(memoryService).getMemoryHistory(1L);
    }

    @Test
    void shouldBackfillMissingEmbeddings() throws Exception {

        given(backfillService.generateMissingEmbeddings())
                .willReturn(3);

        mockMvc.perform(post("/api/memories/backfill-embeddings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processed").value(3))
                .andExpect(jsonPath("$.message")
                        .value("Missing embeddings generated successfully."));

        verify(backfillService).generateMissingEmbeddings();
    }

    @Test
    void shouldDeleteMemory() throws Exception {

        mockMvc.perform(delete("/api/memories/1"))
                .andExpect(status().isOk());

        verify(memoryService).deleteMemory(1L);
    }
}
