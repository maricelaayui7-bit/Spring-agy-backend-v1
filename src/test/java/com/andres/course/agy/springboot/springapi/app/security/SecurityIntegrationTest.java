package com.andres.course.agy.springboot.springapi.app.security;

import com.andres.course.agy.springboot.springapi.app.dto.CustomerDto;
import com.andres.course.agy.springboot.springapi.app.dto.LoginRequest;
import com.andres.course.agy.springboot.springapi.app.dto.UserDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());

    private Cookie loginAndGetCookie(String email, String password) throws Exception {
        LoginRequest login = new LoginRequest(email, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        Cookie cookie = result.getResponse().getCookie("token");
        assertNotNull(cookie);
        return cookie;
    }

    @Test
    @Order(1)
    void testAccessProtectedResourceWithoutTokenShouldReturn401() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message", containsString("Acceso no autorizado")));
    }

    @Test
    @Order(2)
    void testLoginWithBadCredentialsShouldReturn401() throws Exception {
        LoginRequest badLogin = new LoginRequest("admin@example.com", "wrongpassword");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badLogin)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message", containsString("Credenciales inválidas")));
    }

    @Test
    @Order(3)
    void testLoginWithValidCredentialsShouldSetHttpOnlyCookieAndReturnUserData() throws Exception {
        LoginRequest login = new LoginRequest("admin@example.com", "admin123");

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(header().exists("Set-Cookie"))
                .andExpect(header().string("Set-Cookie", containsString("token=")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Lax")))
                .andExpect(jsonPath("$.message").value("Inicio de sesión exitoso"))
                .andExpect(jsonPath("$.user.email").value("admin@example.com"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andReturn();

        String setCookieHeader = result.getResponse().getHeader("Set-Cookie");
        assertNotNull(setCookieHeader);
        assertTrue(setCookieHeader.contains("HttpOnly"));
    }

    @Test
    @Order(4)
    void testGetAuthenticatedUserProfileMe() throws Exception {
        Cookie tokenCookie = loginAndGetCookie("user@example.com", "user123");

        mockMvc.perform(get("/api/auth/me")
                        .cookie(tokenCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.name").value("Standard User"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @Order(5)
    void testLogoutShouldClearCookie() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Set-Cookie"))
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")))
                .andExpect(jsonPath("$.message").value("Sesión cerrada correctamente"));
    }

    // --- REGLAS DE ROL: USER (SOLO LECTURA DE CLIENTES, SIN ACCESO A USERS NI A ADMINISTRAR CLIENTES) ---

    @Test
    @Order(6)
    void testUserRoleCanReadCustomers() throws Exception {
        Cookie userCookie = loginAndGetCookie("user@example.com", "user123");

        mockMvc.perform(get("/api/customers").cookie(userCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)));

        mockMvc.perform(get("/api/customers/1").cookie(userCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/api/customers/page?page=0&size=5").cookie(userCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.totalElements").value(10))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.number").value(0));

        mockMvc.perform(get("/api/customers/page?search=john&page=0&size=5").cookie(userCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("John"));
    }

    @Test
    @Order(7)
    void testUserRoleCannotCreateCustomerShouldReturn403() throws Exception {
        Cookie userCookie = loginAndGetCookie("user@example.com", "user123");
        CustomerDto customer = new CustomerDto(null, "Cliente", "Prueba", "prueba.user@example.com", "123456");

        mockMvc.perform(post("/api/customers")
                        .cookie(userCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customer)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message", containsString("Acceso denegado")));
    }

    @Test
    @Order(8)
    void testUserRoleCannotUpdateCustomerShouldReturn403() throws Exception {
        Cookie userCookie = loginAndGetCookie("user@example.com", "user123");
        CustomerDto customer = new CustomerDto(null, "Andrés", "Modificado", "andres.modificado@example.com", "555-0101");

        mockMvc.perform(put("/api/customers/1")
                        .cookie(userCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customer)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @Order(9)
    void testUserRoleCannotDeleteCustomerShouldReturn403() throws Exception {
        Cookie userCookie = loginAndGetCookie("user@example.com", "user123");

        mockMvc.perform(delete("/api/customers/1").cookie(userCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @Order(10)
    void testUserRoleCannotAccessUsersEndpointShouldReturn403() throws Exception {
        Cookie userCookie = loginAndGetCookie("user@example.com", "user123");

        mockMvc.perform(get("/api/users").cookie(userCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/users/1").cookie(userCookie))
                .andExpect(status().isForbidden());

        String newUserJson = """
                {"name":"Hack","email":"hack@example.com","password":"hackpassword123","roles":["ROLE_ADMIN"]}
                """;
        mockMvc.perform(post("/api/users")
                        .cookie(userCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newUserJson))
                .andExpect(status().isForbidden());
    }

    // --- REGLAS DE ROL: ADMIN (ADMINISTRA CLIENTES Y USERS) ---

    @Test
    @Order(11)
    void testAdminRoleCanAdministerCustomers() throws Exception {
        Cookie adminCookie = loginAndGetCookie("admin@example.com", "admin123");

        // Create customer as ADMIN
        CustomerDto newCustomer = new CustomerDto(null, "AdminCreated", "Customer", "admin.created@example.com", "999-0001");
        MvcResult createResult = mockMvc.perform(post("/api/customers")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newCustomer)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value("admin.created@example.com"))
                .andReturn();

        CustomerDto created = objectMapper.readValue(createResult.getResponse().getContentAsString(), CustomerDto.class);
        Long customerId = created.id();

        // Update customer as ADMIN
        CustomerDto updateCustomer = new CustomerDto(null, "AdminUpdated", "Customer", "admin.updated@example.com", "999-0002");
        mockMvc.perform(put("/api/customers/{id}", customerId)
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateCustomer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("AdminUpdated"))
                .andExpect(jsonPath("$.email").value("admin.updated@example.com"));

        // Delete customer as ADMIN
        mockMvc.perform(delete("/api/customers/{id}", customerId)
                        .cookie(adminCookie))
                .andExpect(status().isOk());
    }

    @Test
    @Order(12)
    void testAdminRoleCanAdministerUsers() throws Exception {
        Cookie adminCookie = loginAndGetCookie("admin@example.com", "admin123");

        // List users as ADMIN
        mockMvc.perform(get("/api/users").cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        // Get user by id as ADMIN
        mockMvc.perform(get("/api/users/1").cookie(adminCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@example.com"));

        // Create user as ADMIN
        String newUserJson = """
                {
                    "name": "Operador",
                    "email": "operador@example.com",
                    "password": "operador123",
                    "roles": ["ROLE_USER"]
                }
                """;
        MvcResult createResult = mockMvc.perform(post("/api/users")
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newUserJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Operador"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn();

        UserDto created = objectMapper.readValue(createResult.getResponse().getContentAsString(), UserDto.class);
        Long newUserId = created.id();

        // Update user as ADMIN
        UserDto updateDto = new UserDto(null, "Operador Renombrado", "operador@example.com", null, Set.of("ROLE_USER"));
        mockMvc.perform(put("/api/users/{id}", newUserId)
                        .cookie(adminCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Operador Renombrado"));

        // Delete user as ADMIN
        mockMvc.perform(delete("/api/users/{id}", newUserId).cookie(adminCookie))
                .andExpect(status().isNoContent());

        // Verify deleted
        mockMvc.perform(get("/api/users/{id}", newUserId).cookie(adminCookie))
                .andExpect(status().isNotFound());
    }
}
