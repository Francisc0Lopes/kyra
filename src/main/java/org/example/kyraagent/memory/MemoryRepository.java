package org.example.kyraagent.memory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MemoryRepository extends JpaRepository<Memory, Long> {

    List<Memory> findByCategory(String category);

    List<Memory> findByContentContainingIgnoreCase(String keyword);

    Optional<Memory> findByCategoryAndContentIgnoreCase(
            String category,
            String content
    );

    List<Memory> findByEmbeddingIsNullOrEmbedding(String embedding);

    @Query("""
        SELECT m
        FROM Memory m
        WHERE m.embedding IS NULL
           OR m.embedding = ''
        """)
    List<Memory> findMemoriesWithoutEmbedding();
}
