package com.andres.course.agy.springboot.springapi.app.controllers;

import com.andres.course.agy.springboot.springapi.app.dto.InvoiceDto;
import com.andres.course.agy.springboot.springapi.app.dto.InvoiceItemDto;
import com.andres.course.agy.springboot.springapi.app.exceptions.CustomerNotFoundException;
import com.andres.course.agy.springboot.springapi.app.exceptions.GlobalExceptionHandler;
import com.andres.course.agy.springboot.springapi.app.exceptions.InvoiceNumberAlreadyExistsException;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceStatus;
import com.andres.course.agy.springboot.springapi.app.security.JwtCookieUtil;
import com.andres.course.agy.springboot.springapi.app.security.JwtService;
import com.andres.course.agy.springboot.springapi.app.services.InvoiceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({InvoiceController.class, CustomerInvoiceController.class})
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class InvoiceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InvoiceService invoiceService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private JwtCookieUtil jwtCookieUtil;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private InvoiceDto sampleInvoice() {
        return new InvoiceDto(
                1L,
                1L,
                "Andrés Guzmán",
                "INV-2026-0001",
                "Consultoría arquitectura",
                new BigDecimal("500.00"),
                InvoiceStatus.PENDING,
                OffsetDateTime.parse("2026-12-10T10:00:00Z"),
                OffsetDateTime.parse("2026-12-25T23:59:59Z"),
                List.of(new InvoiceItemDto(10L, "Diseño Spring Boot", 2, new BigDecimal("250.00"), new BigDecimal("500.00")))
        );
    }

    @Test
    void testFindAll() throws Exception {
        when(invoiceService.findAll()).thenReturn(List.of(sampleInvoice()));

        mockMvc.perform(get("/api/invoices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].invoiceNumber").value("INV-2026-0001"))
                .andExpect(jsonPath("$[0].customerId").value(1))
                .andExpect(jsonPath("$[0].items[0].lineTotal").value(500.00));
    }

    @Test
    void testFindAllPaged() throws Exception {
        Pageable pageable = PageRequest.of(0, 10);
        Page<InvoiceDto> page = new PageImpl<>(List.of(sampleInvoice()), pageable, 1);
        when(invoiceService.findAll(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/invoices/page?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].invoiceNumber").value("INV-2026-0001"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void testFindByIdFoundAndNotFound() throws Exception {
        when(invoiceService.findById(1L)).thenReturn(Optional.of(sampleInvoice()));
        when(invoiceService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/invoices/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/api/invoices/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Factura no encontrada con id: 99"));
    }

    @Test
    void testFindByCustomerIdFoundAndCustomerMissing() throws Exception {
        when(invoiceService.findByCustomerId(1L)).thenReturn(List.of(sampleInvoice()));
        when(invoiceService.findByCustomerId(999L))
                .thenThrow(new CustomerNotFoundException("Cliente no encontrado con id: 999"));

        mockMvc.perform(get("/api/invoices/customer/{customerId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value(1));

        mockMvc.perform(get("/api/customers/{customerId}/invoices", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].invoiceNumber").value("INV-2026-0001"));

        mockMvc.perform(get("/api/customers/{customerId}/invoices", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void testCustomerInvoiceByIdMismatchReturns404() throws Exception {
        when(invoiceService.findById(1L)).thenReturn(Optional.of(sampleInvoice()));

        mockMvc.perform(get("/api/customers/{customerId}/invoices/{invoiceId}", 2L, 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void testCreateValidAndValidationErrors() throws Exception {
        when(invoiceService.save(any(InvoiceDto.class))).thenReturn(sampleInvoice());
        when(invoiceService.saveForCustomer(eq(1L), any(InvoiceDto.class))).thenReturn(sampleInvoice());

        String validJson = """
                {
                    "customerId": 1,
                    "invoiceNumber": "INV-2026-0001",
                    "description": "Consultoría arquitectura",
                    "status": "PENDING",
                    "items": [
                        {
                            "description": "Diseño Spring Boot",
                            "quantity": 2,
                            "unitPrice": 250.00
                        }
                    ]
                }
                """;

        mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.invoiceNumber").value("INV-2026-0001"))
                .andExpect(jsonPath("$.total").value(500.00));

        mockMvc.perform(post("/api/customers/{customerId}/invoices", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(1));

        String invalidJson = """
                {
                    "customerId": 1,
                    "invoiceNumber": "",
                    "items": []
                }
                """;

        mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.invoiceNumber").exists())
                .andExpect(jsonPath("$.errors.items").exists());
    }

    @Test
    void testCreateDuplicateInvoiceNumberHandledByAdvice() throws Exception {
        when(invoiceService.save(any(InvoiceDto.class)))
                .thenThrow(new InvoiceNumberAlreadyExistsException("El número de factura 'INV-2026-0001' ya está en uso"));

        String json = """
                {
                    "customerId": 1,
                    "invoiceNumber": "INV-2026-0001",
                    "items": [
                        {
                            "description": "Item",
                            "quantity": 1,
                            "unitPrice": 100.00
                        }
                    ]
                }
                """;

        mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El número de factura 'INV-2026-0001' ya está en uso"));
    }

    @Test
    void testUpdateAndDelete() throws Exception {
        when(invoiceService.findById(1L)).thenReturn(Optional.of(sampleInvoice()));
        when(invoiceService.update(eq(1L), any(InvoiceDto.class))).thenReturn(Optional.of(sampleInvoice()));
        when(invoiceService.delete(1L)).thenReturn(Optional.of(sampleInvoice()));

        String json = """
                {
                    "customerId": 1,
                    "invoiceNumber": "INV-2026-0001",
                    "description": "Actualizada",
                    "status": "PAID",
                    "items": [
                        {
                            "description": "Diseño Spring Boot",
                            "quantity": 2,
                            "unitPrice": 250.00
                        }
                    ]
                }
                """;

        mockMvc.perform(put("/api/invoices/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(put("/api/customers/{customerId}/invoices/{invoiceId}", 1L, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(delete("/api/invoices/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }
}
