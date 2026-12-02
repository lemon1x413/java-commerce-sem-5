package com.example.spacecatsmarket.persistence;

/** Projection: only what the intergalactic committee's popularity report needs. */
public interface PopularProductView {

    String getName();

    Long getTotalQuantity();
}
