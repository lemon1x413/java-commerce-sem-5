package com.example.spacecatsmarket.persistence;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, Long> {

    @Query("""
            select p.name as name, sum(i.quantity) as totalQuantity
            from OrderItemEntity i join i.product p join i.order o
            where o.createdAt >= :since
            group by p.name
            order by sum(i.quantity) desc, p.name asc
            """)
    List<PopularProductView> findPopularProducts(@Param("since") Instant since, Pageable pageable);
}
