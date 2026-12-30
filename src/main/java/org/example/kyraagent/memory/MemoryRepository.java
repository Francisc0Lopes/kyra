package org.example.kyraagent.memory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemoryRepository extends JpaRepository<Memory, Long> {

    List<Memory> findByCategory(String category);

    List<Memory> findByContentContainingIgnoreCase(String keyword);

    Optional<Memory> findByCategoryAndContentIgnoreCase(
            String category,
            String content
    );
}
