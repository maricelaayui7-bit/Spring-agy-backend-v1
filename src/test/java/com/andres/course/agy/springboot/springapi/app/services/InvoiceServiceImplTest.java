package com.andres.course.agy.springboot.springapi.app.services;

import com.andres.course.agy.springboot.springapi.app.dto.InvoiceDto;
import com.andres.course.agy.springboot.springapi.app.dto.InvoiceItemDto;
import com.andres.course.agy.springboot.springapi.app.exceptions.CustomerNotFoundException;
import com.andres.course.agy.springboot.springapi.app.exceptions.InvoiceNumberAlreadyExistsException;
import com.andres.course.agy.springboot.springapi.app.mappers.InvoiceMapper;
import com.andres.course.agy.springboot.springapi.app.models.Customer;
import com.andres.course.agy.springboot.springapi.app.models.Invoice;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceItem;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceStatus;
import com.andres.course.agy.springboot.springapi.app.repositories.CustomerRepository;
import com.andres.course.agy.springboot.springapi.app.repositories.InvoiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceImplTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private CustomerRepository customerRepository;

    private InvoiceMapper invoiceMapper;
    private InvoiceServiceImpl invoiceService;

    @BeforeEach
    void setUp() {
        invoiceMapper = new InvoiceMapper();
        invoiceService = new InvoiceServiceImpl(invoiceRepository, customerRepository, invoiceMapper);
    }

    @Test
    void testSaveWithoutCustomerIdThrowsException() {
        InvoiceDto dto = new InvoiceDto(
                null,
                null,
                null,
                "INV-TEST-001",
                "Servicio",
                null,
                InvoiceStatus.PENDING,
                null,
                null,
                List.of(new InvoiceItemDto(null, "Item 1", 1, new BigDecimal("100.00"), null))
        );

        assertThrows(IllegalArgumentException.class, () -> invoiceService.save(dto));
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void testSaveWithMissingCustomerThrowsException() {
        InvoiceDto dto = new InvoiceDto(
                null,
                99L,
                null,
                "INV-TEST-001",
                "Servicio",
                null,
                InvoiceStatus.PENDING,
                null,
                null,
                List.of(new InvoiceItemDto(null, "Item 1", 1, new BigDecimal("100.00"), null))
        );

        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> invoiceService.save(dto));
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void testSaveDuplicateInvoiceNumberThrowsException() {
        Customer customer = new Customer(1L, "Andrés", "Guzmán", "andres@example.com", "555-0101");
        Invoice existing = new Invoice();
        existing.setId(10L);
        existing.setInvoiceNumber("INV-2026-0001");

        InvoiceDto dto = new InvoiceDto(
                null,
                1L,
                null,
                "INV-2026-0001",
                "Servicio",
                null,
                InvoiceStatus.PENDING,
                null,
                null,
                List.of(new InvoiceItemDto(null, "Item 1", 1, new BigDecimal("100.00"), null))
        );

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(invoiceRepository.findByInvoiceNumber("INV-2026-0001")).thenReturn(Optional.of(existing));

        assertThrows(InvoiceNumberAlreadyExistsException.class, () -> invoiceService.save(dto));
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void testSaveForCustomerCalculatesTotalAndSaves() {
        Customer customer = new Customer(1L, "Andrés", "Guzmán", "andres@example.com", "555-0101");
        InvoiceDto dto = new InvoiceDto(
                null,
                null,
                null,
                "INV-2026-0099",
                "Consultoría",
                null,
                null,
                null,
                null,
                List.of(
                        new InvoiceItemDto(null, "Arquitectura", 2, new BigDecimal("150.00"), null),
                        new InvoiceItemDto(null, "Soporte", 1, new BigDecimal("50.50"), null)
                )
        );

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(invoiceRepository.findByInvoiceNumber("INV-2026-0099")).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice inv = invocation.getArgument(0);
            inv.setId(15L);
            return inv;
        });

        InvoiceDto saved = invoiceService.saveForCustomer(1L, dto);

        assertNotNull(saved);
        assertEquals(15L, saved.id());
        assertEquals(1L, saved.customerId());
        assertEquals("Andrés Guzmán", saved.customerName());
        assertEquals(InvoiceStatus.PENDING, saved.status());
        assertEquals(new BigDecimal("350.50"), saved.total());
        assertEquals(2, saved.items().size());
        assertEquals(new BigDecimal("300.00"), saved.items().get(0).lineTotal());
        assertEquals(new BigDecimal("50.50"), saved.items().get(1).lineTotal());
    }

    @Test
    void testUpdateDuplicateInvoiceNumberThrowsException() {
        Customer customer = new Customer(1L, "Andrés", "Guzmán", "andres@example.com", "555-0101");
        Invoice current = new Invoice();
        current.setId(1L);
        current.setCustomer(customer);
        current.setInvoiceNumber("INV-1");

        Invoice other = new Invoice();
        other.setId(2L);
        other.setCustomer(customer);
        other.setInvoiceNumber("INV-2");

        InvoiceDto updateDto = new InvoiceDto(
                1L,
                1L,
                null,
                "INV-2",
                "Actualizada",
                null,
                InvoiceStatus.PAID,
                OffsetDateTime.now(),
                null,
                List.of(new InvoiceItemDto(null, "Item", 1, new BigDecimal("10.00"), null))
        );

        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(current));
        when(invoiceRepository.findByInvoiceNumber("INV-2")).thenReturn(Optional.of(other));

        assertThrows(InvoiceNumberAlreadyExistsException.class, () -> invoiceService.update(1L, updateDto));
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void testUpdateReplacesItemsAndRecalculatesTotal() {
        Customer customer = new Customer(1L, "Andrés", "Guzmán", "andres@example.com", "555-0101");
        Invoice current = new Invoice();
        current.setId(1L);
        current.setCustomer(customer);
        current.setInvoiceNumber("INV-1");
        current.setStatus(InvoiceStatus.PENDING);
        current.addItem(new InvoiceItem("Viejo", 1, new BigDecimal("100.00")));
        current.recalculateTotal();

        InvoiceDto updateDto = new InvoiceDto(
                1L,
                1L,
                null,
                "INV-1",
                "Actualizada",
                null,
                InvoiceStatus.PAID,
                OffsetDateTime.now(),
                null,
                List.of(new InvoiceItemDto(null, "Nuevo", 3, new BigDecimal("40.00"), null))
        );

        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(current));
        when(invoiceRepository.findByInvoiceNumber("INV-1")).thenReturn(Optional.of(current));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Optional<InvoiceDto> result = invoiceService.update(1L, updateDto);

        assertTrue(result.isPresent());
        assertEquals(InvoiceStatus.PAID, result.get().status());
        assertEquals(new BigDecimal("120.00"), result.get().total());
        assertEquals(1, result.get().items().size());
        assertEquals("Nuevo", result.get().items().get(0).description());
    }

    @Test
    void testFindByCustomerIdNotFoundThrowsException() {
        when(customerRepository.existsById(999L)).thenReturn(false);

        assertThrows(CustomerNotFoundException.class, () -> invoiceService.findByCustomerId(999L));
        verify(invoiceRepository, never()).findByCustomerIdOrderByIssuedAtDesc(any());
    }

    @Test
    void testFindAllPagedWithSearch() {
        Customer customer = new Customer(1L, "Andrés", "Guzmán", "andres@example.com", "555-0101");
        Invoice invoice = new Invoice();
        invoice.setId(1L);
        invoice.setCustomer(customer);
        invoice.setInvoiceNumber("INV-2026-0001");
        invoice.setTotal(new BigDecimal("100.00"));
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setIssuedAt(OffsetDateTime.now());

        Pageable pageable = PageRequest.of(0, 10);
        Page<Invoice> page = new PageImpl<>(List.of(invoice), pageable, 1);
        when(invoiceRepository.search("INV-2026", pageable)).thenReturn(page);

        Page<InvoiceDto> result = invoiceService.findAll("INV-2026", pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("INV-2026-0001", result.getContent().get(0).invoiceNumber());
        verify(invoiceRepository).search("INV-2026", pageable);
    }

    @Test
    void testDeleteFoundAndNotFound() {
        Customer customer = new Customer(1L, "Andrés", "Guzmán", "andres@example.com", "555-0101");
        Invoice invoice = new Invoice();
        invoice.setId(5L);
        invoice.setCustomer(customer);
        invoice.setInvoiceNumber("INV-5");
        invoice.setTotal(new BigDecimal("25.00"));
        invoice.setStatus(InvoiceStatus.DRAFT);

        when(invoiceRepository.findById(5L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<InvoiceDto> deleted = invoiceService.delete(5L);
        Optional<InvoiceDto> missing = invoiceService.delete(99L);

        assertTrue(deleted.isPresent());
        assertEquals(5L, deleted.get().id());
        verify(invoiceRepository).delete(invoice);
        assertTrue(missing.isEmpty());
    }
}
