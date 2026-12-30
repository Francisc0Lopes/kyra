package org.example.kyraagent.memory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MemoryHistoryRepository
        extends JpaRepository<MemoryHistory, Long> {

    List<MemoryHistory> findByMemoryIdOrderByCreatedAtAsc(Long memoryId);
}
