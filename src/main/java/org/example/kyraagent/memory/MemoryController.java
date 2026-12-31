package org.example.kyraagent.memory;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/memories")
public class MemoryController {

    private final MemoryService memoryService;
    private final MemoryEmbeddingBackfillService backfillService;

    public MemoryController(MemoryService memoryService,
                            MemoryEmbeddingBackfillService backfillService
    ) {
        this.memoryService = memoryService;
        this.backfillService=backfillService;
    }

    @PostMapping
    public Memory createMemory(@RequestBody MemoryRequest request) {
        return memoryService.saveMemory(
                request.category(),
                request.content()
        );
    }

    @GetMapping
    public List<Memory> getAllMemories() {
        return memoryService.getAllMemories();
    }

    @GetMapping("/{id}")
    public Memory getMemoryById(@PathVariable Long id) {
        return memoryService.getMemoryById(id);
    }

    @PutMapping("/{id}")
    public Memory updateMemory(
            @PathVariable Long id,
            @RequestBody MemoryUpdateRequest request
    ) {
        return memoryService.updateMemory(
                id,
                request.content()
        );
    }

    @GetMapping("/{id}/history")
    public List<MemoryHistory> getMemoryHistory(@PathVariable Long id) {
        return memoryService.getMemoryHistory(id);
    }

    @DeleteMapping("/{id}")
    public void deleteMemory(@PathVariable Long id) {
        memoryService.deleteMemory(id);
    }

    @PostMapping("/backfill-embeddings")
    public BackfillResponse backfillEmbeddings() {

        int processed = backfillService.generateMissingEmbeddings();

        return new BackfillResponse(
                processed,
                "Missing embeddings generated successfully."
        );
    }

    public record BackfillResponse(
            int processed,
            String message
    ) {}

    public record MemoryRequest(
            String category,
            String content
    ) {}

    public record MemoryUpdateRequest(
            String content
    ) {}
}
