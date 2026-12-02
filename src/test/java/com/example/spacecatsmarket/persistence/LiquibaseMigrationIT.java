package com.example.spacecatsmarket.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.spacecatsmarket.TestcontainersConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/** Checks the schema the migrations really produced, not what the entities assume. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfig.class)
class LiquibaseMigrationIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CustomerJpaRepository customers;

    @Test
    void sequencesStepByFiftyToMatchHibernateAllocationSize() {
        List<String> names = List.of("category_id_seq", "product_id_seq", "orders_id_seq",
                "order_item_id_seq", "customer_id_seq");
        for (String name : names) {
            Long step = jdbc.queryForObject(
                    "select increment_by from pg_sequences where sequencename = ?", Long.class, name);
            assertThat(step).as(name).isEqualTo(50);
        }
    }

    @Test
    void expectedIndexesExist() {
        List<String> indexes = jdbc.queryForList(
                "select indexname from pg_indexes where schemaname = 'public'", String.class);
        assertThat(indexes).contains("idx_product_name", "idx_product_category_id",
                "idx_order_item_product_id", "uq_product_category_lower_name");
    }

    @Test
    void productNameUniquenessIsPerCategoryAndIgnoresCase() {
        String definition = jdbc.queryForObject(
                "select indexdef from pg_indexes where indexname = 'uq_product_category_lower_name'",
                String.class);
        assertThat(definition).contains("UNIQUE").contains("category_id").contains("lower(");
    }

    @Test
    void databaseIsTaggedWithTheLatestVersion() {
        List<String> tags = jdbc.queryForList(
                "select tag from databasechangelog where tag is not null order by orderexecuted", String.class);
        assertThat(tags).containsExactly("1.0.0", "1.1.0", "1.2.0");
    }

    @Test
    void customerEmailIsUnique() {
        CustomerEntity first = customer("cat@cosmo.test");
        customers.saveAndFlush(first);
        assertThat(customers.findByEmail("cat@cosmo.test")).isPresent();

        // the failed insert aborts the transaction, so nothing may be queried after it
        assertThatThrownBy(() -> customers.saveAndFlush(customer("cat@cosmo.test")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_customer_email");
    }

    private static CustomerEntity customer(String email) {
        CustomerEntity customer = new CustomerEntity();
        customer.setEmail(email);
        customer.setName("Cosmo Cat");
        return customer;
    }
}
