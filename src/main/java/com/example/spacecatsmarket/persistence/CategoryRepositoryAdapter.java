package com.example.spacecatsmarket.persistence;

import com.example.spacecatsmarket.domain.Category;
import com.example.spacecatsmarket.repository.CategoryRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CategoryRepositoryAdapter implements CategoryRepository {

    private final CategoryJpaRepository categories;

    @Override
    public List<Category> findAll() {
        return categories.findAll().stream().map(CategoryEntity::toDomain).toList();
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return categories.findByReference(id).map(CategoryEntity::toDomain);
    }

    @Override
    @Transactional
    public Category save(Category category) {
        CategoryEntity entity = new CategoryEntity();
        entity.setReference(category.getId());
        entity.setName(category.getName());
        // flush so unique-constraint violations surface here, not at commit
        return categories.saveAndFlush(entity).toDomain();
    }

    @Override
    @Transactional
    public Optional<Category> rename(UUID id, String name) {
        return categories.findByReference(id).map(entity -> {
            entity.setName(name);
            return categories.saveAndFlush(entity).toDomain();
        });
    }

    @Override
    @Transactional
    public boolean deleteById(UUID id) {
        Optional<CategoryEntity> entity = categories.findByReference(id);
        entity.ifPresent(categories::delete);
        categories.flush(); // surface a foreign-key violation here, not at commit
        return entity.isPresent();
    }
}
