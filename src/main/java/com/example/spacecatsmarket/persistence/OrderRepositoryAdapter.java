package com.example.spacecatsmarket.persistence;

import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.OrderEntry;
import com.example.spacecatsmarket.domain.PopularProduct;
import com.example.spacecatsmarket.exception.UnknownReferenceException;
import com.example.spacecatsmarket.repository.OrderRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.hibernate.Session;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
@RequiredArgsConstructor
public class OrderRepositoryAdapter implements OrderRepository {

    private final OrderJpaRepository orders;
    private final ProductJpaRepository products;
    private final EntityManager entityManager;

    @Override
    public Order save(Order order) {
        OrderEntity entity = new OrderEntity();
        entity.setOrderNumber(order.getId());
        entity.setCreatedAt(order.getCreatedAt().toInstant(ZoneOffset.UTC));
        addItems(entity, order.getEntries());
        return toDomain(orders.saveAndFlush(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findByNumber(UUID number) {
        return findEntity(number).map(this::toDomain);
    }

    @Override
    public Optional<Order> replaceEntries(UUID number, List<OrderEntry> entries) {
        return findEntity(number).map(entity -> {
            entity.getItems().clear();
            orders.flush(); // delete the old rows first: new rows may repeat an (order, product) pair
            addItems(entity, entries);
            return toDomain(orders.saveAndFlush(entity));
        });
    }

    @Override
    public boolean deleteByNumber(UUID number) {
        Optional<OrderEntity> entity = findEntity(number);
        entity.ifPresent(orders::delete);
        return entity.isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PopularProduct> findPopularProducts(Instant since, int limit) {
        return orders.findPopularProducts(since, PageRequest.of(0, limit)).stream()
                .map(v -> new PopularProduct(v.getName(), v.getTotalQuantity()))
                .toList();
    }

    private Optional<OrderEntity> findEntity(UUID number) {
        return entityManager.unwrap(Session.class)
                .bySimpleNaturalId(OrderEntity.class).loadOptional(number);
    }

    /** One query for all products of the order, not one per line. */
    private void addItems(OrderEntity order, List<OrderEntry> entries) {
        List<UUID> ids = entries.stream().map(e -> e.getProduct().getId()).distinct().toList();
        Map<UUID, ProductEntity> byReference = products.findByReferenceIn(ids).stream()
                .collect(Collectors.toMap(ProductEntity::getReference, Function.identity()));
        for (OrderEntry entry : entries) {
            UUID productId = entry.getProduct().getId();
            ProductEntity product = byReference.get(productId);
            if (product == null) {
                throw new UnknownReferenceException("product", productId);
            }
            OrderItemEntity item = new OrderItemEntity();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(entry.getQuantity());
            item.setUnitPrice(product.getPrice()); // price is frozen at purchase time
            order.getItems().add(item);
        }
    }

    private Order toDomain(OrderEntity entity) {
        return Order.builder()
                .id(entity.getOrderNumber())
                .createdAt(LocalDateTime.ofInstant(entity.getCreatedAt(), ZoneOffset.UTC))
                .entries(entity.getItems().stream()
                        .map(i -> OrderEntry.builder()
                                .product(i.getProduct().toDomain()).quantity(i.getQuantity()).build())
                        .toList())
                .build();
    }
}
