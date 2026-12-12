package com.andres.course.agy.springboot.springapi.app.dto;

import com.andres.course.agy.springboot.springapi.app.models.InvoiceStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record InvoiceDto(
        Long id,
        Long customerId,
        @JsonProperty(access = JsonProperty.Access.READ_ONLY) String customerName,
        @NotBlank(message = "El número de factura es obligatorio") String invoiceNumber,
        String description,
        @JsonProperty(access = JsonProperty.Access.READ_ONLY) BigDecimal total,
        InvoiceStatus status,
        OffsetDateTime issuedAt,
        OffsetDateTime dueAt,
        @NotEmpty(message = "La factura debe contener al menos un ítem") @Valid List<InvoiceItemDto> items
) {
}
