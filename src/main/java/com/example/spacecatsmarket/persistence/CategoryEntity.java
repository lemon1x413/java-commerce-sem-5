package com.example.spacecatsmarket.persistence;

import com.example.spacecatsmarket.domain.Category;
import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.BatchSize;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "category")
@BatchSize(size = 50)
@Getter
@Setter
@NoArgsConstructor
public class CategoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "category_seq")
    @SequenceGenerator(name = "category_seq", sequenceName = "category_id_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, updatable = false)
    private UUID reference;

    @Column(nullable = false)
    private String name;

    public Category toDomain() {
        return Category.builder().id(reference).name(name).build();
    }
}
