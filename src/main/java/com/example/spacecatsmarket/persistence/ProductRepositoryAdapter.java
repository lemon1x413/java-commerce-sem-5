package com.example.spacecatsmarket.persistence;

import com.example.spacecatsmarket.domain.PageResult;
import com.example.spacecatsmarket.domain.Product;
import com.example.spacecatsmarket.exception.UnknownReferenceException;
import com.example.spacecatsmarket.repository.ProductRepository;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@RequiredArgsConstructor
public class ProductRepositoryAdapter implements ProductRepository {

    private final ProductJpaRepository products;
    private final CategoryJpaRepository categories;

    @Override
    @Transactional(readOnly = true)
    public PageResult<Product> findPage(int page, int size) {
        Page<ProductEntity> result = products.findAll(PageRequest.of(page, size, Sort.by("id")));
        return new PageResult<>(
                result.map(ProductEntity::toDomain).getContent(), page, size, result.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> findById(UUID id) {
        return products.findByReference(id).map(ProductEntity::toDomain);
    }

    @Override
    public Product save(Product product) {
        ProductEntity entity = new ProductEntity();
        entity.setReference(product.getId());
        return write(entity, product);
    }

    @Override
    public Optional<Product> update(UUID id, UnaryOperator<Product> updater) {
        return products.findByReference(id)
                .map(entity -> write(entity, updater.apply(entity.toDomain())));
    }

    @Override
    public boolean deleteById(UUID id) {
        boolean deleted = products.deleteByReference(id) > 0;
        products.flush(); // surface a foreign-key violation here, not at commit
        return deleted;
    }

    private Product write(ProductEntity entity, Product product) {
        UUID categoryId = product.getCategory().getId();
        entity.setName(product.getName());
        entity.setDescription(product.getDescription());
        entity.setPrice(product.getPrice());
        entity.setCategory(categories.findByReference(categoryId)
                .orElseThrow(() -> new UnknownReferenceException("category", categoryId)));
        // flush so unique-constraint violations surface here, not at commit
        return products.saveAndFlush(entity).toDomain();
    }
}
