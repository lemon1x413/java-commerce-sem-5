package com.example.spacecatsmarket.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spacecatsmarket.TestcontainersConfig;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

/** Two "requests" read the same product; the second write must fail, not overwrite. */
@SpringBootTest
@Import(TestcontainersConfig.class)
class ProductVersionIT {

    private static final UUID YARN = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private ProductJpaRepository products;
    @Autowired
    private CategoryJpaRepository categories;
    @Autowired
    private TransactionTemplate tx;

    @Test
    void staleWriteIsRejected() {
        UUID ref = UUID.randomUUID();
        tx.executeWithoutResult(s -> {
            ProductEntity p = new ProductEntity();
            p.setReference(ref);
            p.setName("Version Star " + ref);
            p.setPrice(BigDecimal.ONE);
            p.setCategory(categories.findByReference(YARN).orElseThrow());
            products.save(p);
        });

        ProductEntity stale = tx.execute(s -> products.findByReference(ref).orElseThrow());
        tx.executeWithoutResult(s -> products.findByReference(ref).orElseThrow().setPrice(BigDecimal.TEN));

        stale.setPrice(BigDecimal.TWO);
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> products.saveAndFlush(stale)))
                .isInstanceOf(OptimisticLockingFailureException.class);
        BigDecimal stored = tx.execute(s -> products.findByReference(ref).orElseThrow().getPrice());
        assertThat(stored).isEqualByComparingTo(BigDecimal.TEN);
    }
}
