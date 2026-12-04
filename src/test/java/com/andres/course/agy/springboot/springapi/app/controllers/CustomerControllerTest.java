package com.andres.course.agy.springboot.springapi.app.controllers;

import com.andres.course.agy.springboot.springapi.app.dto.CustomerDto;
import com.andres.course.agy.springboot.springapi.app.exceptions.EmailAlreadyExistsException;
import com.andres.course.agy.springboot.springapi.app.exceptions.GlobalExceptionHandler;
import com.andres.course.agy.springboot.springapi.app.services.CustomerService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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

@WebMvcTest(CustomerController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private com.andres.course.agy.springboot.springapi.app.security.JwtService jwtService;

    @MockitoBean
    private com.andres.course.agy.springboot.springapi.app.security.JwtCookieUtil jwtCookieUtil;

    @MockitoBean
    private org.springframework.security.core.userdetails.UserDetailsService userDetailsService;

    @Test
    void testFindAll() throws Exception {
        CustomerDto customer = new CustomerDto(1L, "John", "Doe", "john.doe@example.com", "123456789");
        when(customerService.findAll()).thenReturn(List.of(customer));

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("John"))
                .andExpect(jsonPath("$[0].lastname").value("Doe"))
                .andExpect(jsonPath("$[0].email").value("john.doe@example.com"))
                .andExpect(jsonPath("$[0].phone").value("123456789"));
    }

    @Test
    void testFindAllPaged() throws Exception {
        CustomerDto customer = new CustomerDto(1L, "John", "Doe", "john.doe@example.com", "123456789");
        Pageable pageable = PageRequest.of(0, 10);
        Page<CustomerDto> page = new PageImpl<>(List.of(customer), pageable, 1);
        when(customerService.findAll(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/customers/page?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name").value("John"))
                .andExpect(jsonPath("$.content[0].lastname").value("Doe"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void testFindByIdFound() throws Exception {
        CustomerDto customer = new CustomerDto(1L, "John", "Doe", "john.doe@example.com", "123456789");
        when(customerService.findById(1L)).thenReturn(Optional.of(customer));

        mockMvc.perform(get("/api/customers/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("John"));
    }

    @Test
    void testFindByIdNotFoundHandledByAdvice() throws Exception {
        when(customerService.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/customers/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Cliente no encontrado con id: 99"))
                .andExpect(jsonPath("$.path").value("/api/customers/99"));
    }

    @Test
    void testFindByEmailFound() throws Exception {
        CustomerDto customer = new CustomerDto(1L, "John", "Doe", "john.doe@example.com", "123456789");
        when(customerService.findByEmail("john.doe@example.com")).thenReturn(Optional.of(customer));

        mockMvc.perform(get("/api/customers/email/{email}", "john.doe@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("john.doe@example.com"));
    }

    @Test
    void testFindByEmailNotFoundHandledByAdvice() throws Exception {
        when(customerService.findByEmail("notfound@example.com")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/customers/email/{email}", "notfound@example.com"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Cliente no encontrado con el email: notfound@example.com"))
                .andExpect(jsonPath("$.path").value("/api/customers/email/notfound@example.com"));
    }

    @Test
    void testCreateValid() throws Exception {
        CustomerDto created = new CustomerDto(1L, "John", "Doe", "john.doe@example.com", "123456789");
        when(customerService.save(any(CustomerDto.class))).thenReturn(created);

        String json = """
                {
                    "name": "John",
                    "lastname": "Doe",
                    "email": "john.doe@example.com",
                    "phone": "123456789"
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("John"))
                .andExpect(jsonPath("$.email").value("john.doe@example.com"));
    }

    @Test
    void testCreateEmailAlreadyInUseHandledByAdvice() throws Exception {
        when(customerService.save(any(CustomerDto.class)))
                .thenThrow(new EmailAlreadyExistsException("El email 'john.doe@example.com' ya está en uso"));

        String json = """
                {
                    "name": "John",
                    "lastname": "Doe",
                    "email": "john.doe@example.com",
                    "phone": "123456789"
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("El email 'john.doe@example.com' ya está en uso"))
                .andExpect(jsonPath("$.path").value("/api/customers"));
    }

    @Test
    void testCreateInvalidFailsValidation() throws Exception {
        String invalidJson = """
                {
                    "name": "",
                    "lastname": "",
                    "email": "not-an-email",
                    "phone": "123456789"
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.lastname").exists())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void testUpdateValid() throws Exception {
        CustomerDto updated = new CustomerDto(1L, "Jane", "Doe", "jane.doe@example.com", "987654321");
        when(customerService.update(eq(1L), any(CustomerDto.class))).thenReturn(Optional.of(updated));

        String json = """
                {
                    "name": "Jane",
                    "lastname": "Doe",
                    "email": "jane.doe@example.com",
                    "phone": "987654321"
                }
                """;

        mockMvc.perform(put("/api/customers/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Jane"));
    }

    @Test
    void testUpdateNotFoundHandledByAdvice() throws Exception {
        when(customerService.update(eq(1L), any(CustomerDto.class))).thenReturn(Optional.empty());

        String json = """
                {
                    "name": "Jane",
                    "lastname": "Doe",
                    "email": "jane.doe@example.com",
                    "phone": "987654321"
                }
                """;

        mockMvc.perform(put("/api/customers/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Cliente no encontrado con id: 1"));
    }

    @Test
    void testUpdateEmailAlreadyInUseHandledByAdvice() throws Exception {
        when(customerService.update(eq(1L), any(CustomerDto.class)))
                .thenThrow(new EmailAlreadyExistsException("El email 'existing@example.com' ya está en uso"));

        String json = """
                {
                    "name": "Jane",
                    "lastname": "Doe",
                    "email": "existing@example.com",
                    "phone": "987654321"
                }
                """;

        mockMvc.perform(put("/api/customers/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("El email 'existing@example.com' ya está en uso"));
    }

    @Test
    void testDeleteFound() throws Exception {
        CustomerDto deleted = new CustomerDto(1L, "John", "Doe", "john.doe@example.com", "123456789");
        when(customerService.delete(1L)).thenReturn(Optional.of(deleted));

        mockMvc.perform(delete("/api/customers/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void testDeleteNotFoundHandledByAdvice() throws Exception {
        when(customerService.delete(1L)).thenReturn(Optional.empty());

        mockMvc.perform(delete("/api/customers/{id}", 1L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Cliente no encontrado con id: 1"));
    }
}
