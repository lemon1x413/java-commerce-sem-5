package com.example.spacecatsmarket.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spacecatsmarket.TestcontainersConfig;
import com.example.spacecatsmarket.domain.Category;
import com.example.spacecatsmarket.domain.Order;
import com.example.spacecatsmarket.domain.OrderEntry;
import com.example.spacecatsmarket.domain.PageResult;
import com.example.spacecatsmarket.domain.PopularProduct;
import com.example.spacecatsmarket.domain.Product;
import com.example.spacecatsmarket.exception.UnknownReferenceException;
import com.example.spacecatsmarket.persistence.CategoryRepositoryAdapter;
import com.example.spacecatsmarket.persistence.OrderRepositoryAdapter;
import com.example.spacecatsmarket.persistence.ProductRepositoryAdapter;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/** Sliced context (JPA + Liquibase only) against a real PostgreSQL; each test rolls back. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfig.class, ProductRepositoryAdapter.class,
        CategoryRepositoryAdapter.class, OrderRepositoryAdapter.class})
@DisplayName("Persistence IT")
class PersistenceIT {

    private static final UUID YARN = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID FOOD = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired
    private ProductRepository products;
    @Autowired
    private CategoryRepository categories;
    @Autowired
    private OrderRepository orders;
    @Autowired
    private EntityManager entityManager;

    @Test
    void liquibaseSeedsCategoriesAndProducts() {
        assertThat(categories.findAll()).extracting(Category::getName)
                .contains("Cosmic Yarn", "Space Food", "Galactic Toys");
        assertThat(products.findPage(0, 100).totalElements()).isGreaterThanOrEqualTo(5);
        assertThat(categories.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void productCrud() {
        Product saved = products.save(product("Star Ball", YARN));
        assertThat(products.findById(saved.getId())).contains(saved);
        assertThat(saved.getCategory().getName()).isEqualTo("Cosmic Yarn");

        Product updated = products.update(saved.getId(),
                p -> p.toBuilder().name("Lunar Ball").category(category(FOOD)).build()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("Lunar Ball");
        assertThat(products.findById(saved.getId()).orElseThrow().getCategory().getName()).isEqualTo("Space Food");

        assertThat(products.deleteById(saved.getId())).isTrue();
        assertThat(products.deleteById(saved.getId())).isFalse();
        assertThat(products.findById(saved.getId())).isEmpty();
        assertThat(products.update(saved.getId(), p -> p)).isEmpty();
    }

    @Test
    void pagingReportsTotalsAndHasNext() {
        long total = products.findPage(0, 1).totalElements();
        PageResult<Product> first = products.findPage(0, 2);
        assertThat(first.content()).hasSize(2);
        assertThat(first.hasNext()).isTrue();
        assertThat(products.findPage(0, (int) total).hasNext()).isFalse();
        assertThat(products.findPage(1000, 2).content()).isEmpty();
    }

    @Test
    void productNameIsUniqueOnlyWithinCategory() {
        products.save(product("Comet Rope", YARN));
        products.save(product("Comet Rope", FOOD));
        assertThatThrownBy(() -> products.save(product("Comet Rope", YARN)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void productNameUniquenessIgnoresLetterCase() {
        products.save(product("Comet Rope", YARN));
        assertThatThrownBy(() -> products.save(product("COMET rope", YARN)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void unknownCategoryIsRejected() {
        assertThatThrownBy(() -> products.save(product("Star Ball", UUID.randomUUID())))
                .isInstanceOf(UnknownReferenceException.class);
    }

    @Test
    void orderCrudByNaturalId() {
        Product yarn = products.save(product("Star Ball", YARN));
        UUID number = UUID.randomUUID();

        Order saved = orders.save(order(number, entry(yarn, 3)));
        assertThat(saved.getEntries()).hasSize(1);

        Order found = orders.findByNumber(number).orElseThrow();
        assertThat(found.getId()).isEqualTo(number);
        assertThat(found.getEntries().getFirst().getQuantity()).isEqualTo(3);

        assertThat(orders.deleteByNumber(number)).isTrue();
        assertThat(orders.deleteByNumber(number)).isFalse();
        assertThat(orders.findByNumber(number)).isEmpty();
    }

    @Test
    void orderWithUnknownProductIsRejected() {
        Product ghost = product("Ghost", YARN).toBuilder().id(UUID.randomUUID()).build();
        assertThatThrownBy(() -> orders.save(order(UUID.randomUUID(), entry(ghost, 1))))
                .isInstanceOf(UnknownReferenceException.class);
    }

    @Test
    void productInOrderCannotBeDeleted() {
        Product yarn = products.save(product("Star Ball", YARN));
        orders.save(order(UUID.randomUUID(), entry(yarn, 1)));
        entityManager.clear(); // like a later request: the order item is no longer in memory
        assertThatThrownBy(() -> {
            products.deleteById(yarn.getId());
            entityManager.flush();
        }).hasMessageContaining("fk_order_item_product");
    }

    @Test
    void popularProductsAreRankedByQuantityAndFilteredBySince() {
        Instant before = Instant.now().minusMillis(5); // ignores orders other test classes committed earlier
        Product ball = products.save(product("Star Ball", YARN));
        Product rope = products.save(product("Comet Rope", FOOD));
        orders.save(order(UUID.randomUUID(), entry(ball, 2), entry(rope, 5)));
        orders.save(order(UUID.randomUUID(), entry(ball, 4)));

        List<PopularProduct> top = orders.findPopularProducts(before, 10);
        assertThat(top).containsExactly(new PopularProduct("Star Ball", 6), new PopularProduct("Comet Rope", 5));
        assertThat(orders.findPopularProducts(before, 1)).hasSize(1);
        assertThat(orders.findPopularProducts(Instant.now().plusSeconds(3600), 10)).isEmpty();
    }

    private static Category category(UUID id) {
        return Category.builder().id(id).build();
    }

    private static Product product(String name, UUID categoryId) {
        return Product.builder().id(UUID.randomUUID()).name(name).description("d")
                .price(new BigDecimal("9.99")).category(category(categoryId)).build();
    }

    private static OrderEntry entry(Product product, int quantity) {
        return OrderEntry.builder().product(product).quantity(quantity).build();
    }

    private static Order order(UUID number, OrderEntry... entries) {
        return Order.builder().id(number).entries(List.of(entries))
                .createdAt(LocalDateTime.now(ZoneOffset.UTC)).build();
    }
}
