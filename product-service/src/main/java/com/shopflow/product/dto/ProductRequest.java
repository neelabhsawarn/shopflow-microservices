package com.shopflow.product.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(

        @NotBlank(message = "Product name is required")
        @Size(max = 255)
        String name,

        String description,

        @NotBlank(message = "SKU is required")
        @Size(max = 100)
        String sku,

        @NotNull(message = "Price is required")
        @PositiveOrZero(message = "Price cannot be negative")
        @Digits(integer = 10, fraction = 2)
        BigDecimal price

) {
}