package com.andres.course.agy.springboot.springapi.app.controllers;

import com.andres.course.agy.springboot.springapi.app.dto.InvoiceDto;
import com.andres.course.agy.springboot.springapi.app.exceptions.InvoiceNotFoundException;
import com.andres.course.agy.springboot.springapi.app.services.InvoiceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/customers/{customerId}/invoices")
public class CustomerInvoiceController {

    private final InvoiceService invoiceService;

    public CustomerInvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<InvoiceDto>> findByCustomerId(@PathVariable Long customerId) {
        return ResponseEntity.ok(invoiceService.findByCustomerId(customerId));
    }

    @GetMapping("/{invoiceId}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<InvoiceDto> findCustomerInvoiceById(
            @PathVariable Long customerId,
            @PathVariable Long invoiceId) {
        return invoiceService.findById(invoiceId)
                .filter(invoice -> customerId.equals(invoice.customerId()))
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Factura no encontrada con id: " + invoiceId + " para el cliente: " + customerId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InvoiceDto> createForCustomer(
            @PathVariable Long customerId,
            @Valid @RequestBody InvoiceDto invoiceDto) {
        InvoiceDto savedInvoice = invoiceService.saveForCustomer(customerId, invoiceDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedInvoice);
    }

    @PutMapping("/{invoiceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InvoiceDto> updateCustomerInvoice(
            @PathVariable Long customerId,
            @PathVariable Long invoiceId,
            @Valid @RequestBody InvoiceDto invoiceDto) {
        InvoiceDto existing = invoiceService.findById(invoiceId)
                .filter(inv -> customerId.equals(inv.customerId()))
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Factura no encontrada con id: " + invoiceId + " para el cliente: " + customerId));

        InvoiceDto scopedDto = new InvoiceDto(
                existing.id(),
                customerId,
                invoiceDto.customerName(),
                invoiceDto.invoiceNumber(),
                invoiceDto.description(),
                invoiceDto.total(),
                invoiceDto.status(),
                invoiceDto.issuedAt(),
                invoiceDto.dueAt(),
                invoiceDto.items()
        );

        return invoiceService.update(invoiceId, scopedDto)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Factura no encontrada con id: " + invoiceId + " para el cliente: " + customerId));
    }

    @DeleteMapping("/{invoiceId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<InvoiceDto> deleteCustomerInvoice(
            @PathVariable Long customerId,
            @PathVariable Long invoiceId) {
        invoiceService.findById(invoiceId)
                .filter(inv -> customerId.equals(inv.customerId()))
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Factura no encontrada con id: " + invoiceId + " para el cliente: " + customerId));

        return invoiceService.delete(invoiceId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new InvoiceNotFoundException(
                        "Factura no encontrada con id: " + invoiceId + " para el cliente: " + customerId));
    }
}
