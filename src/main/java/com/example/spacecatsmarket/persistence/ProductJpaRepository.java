package com.example.spacecatsmarket.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, Long> {

    @Override
    @EntityGraph(attributePaths = "category")
    Page<ProductEntity> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Optional<ProductEntity> findByReference(UUID reference);

    @EntityGraph(attributePaths = "category")
    List<ProductEntity> findByReferenceIn(Collection<UUID> references);

    long deleteByReference(UUID reference);
}
