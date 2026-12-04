package com.example.spacecatsmarket.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ApiKeyFilterTest {

    @Test
    void blankKeyIsRejectedAtStartup() {
        assertThatThrownBy(() -> new ApiKeyFilter(" ")).isInstanceOf(IllegalStateException.class);
    }
}
