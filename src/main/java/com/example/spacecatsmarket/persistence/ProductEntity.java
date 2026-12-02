package com.example.spacecatsmarket.persistence;

import com.example.spacecatsmarket.domain.Product;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "product")
@BatchSize(size = 50)
@Getter
@Setter
@NoArgsConstructor
public class ProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "product_seq")
    @SequenceGenerator(name = "product_seq", sequenceName = "product_id_seq", allocationSize = 50)
    private Long id;

    // optimistic lock: a concurrent update fails instead of silently overwriting
    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private UUID reference;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private BigDecimal price;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private CategoryEntity category;

    public Product toDomain() {
        return Product.builder().id(reference).name(name).description(description)
                .price(price).category(category.toDomain()).build();
    }
}
