package com.andres.course.agy.springboot.springapi.app.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record InvoiceItemDto(
        Long id,
        @NotBlank(message = "La descripción del ítem es obligatoria") String description,
        @NotNull(message = "La cantidad es obligatoria") @Min(value = 1, message = "La cantidad debe ser mayor o igual a 1") Integer quantity,
        @NotNull(message = "El precio unitario es obligatorio") @DecimalMin(value = "0.00", message = "El precio unitario no puede ser negativo") BigDecimal unitPrice,
        @JsonProperty(access = JsonProperty.Access.READ_ONLY) BigDecimal lineTotal
) {
}
