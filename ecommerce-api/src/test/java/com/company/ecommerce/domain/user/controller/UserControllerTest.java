package com.company.ecommerce.domain.user.controller;

import com.company.ecommerce.common.response.ApiResponse;
import com.company.ecommerce.domain.user.dto.request.CreateUserRequest;
import com.company.ecommerce.domain.user.dto.response.UserResponse;
import com.company.ecommerce.domain.user.entity.User;
import com.company.ecommerce.domain.user.exception.UserNotFoundException;
import com.company.ecommerce.domain.user.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  CONTROLLER (SLICE) TEST — HTTP layer only                        ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Supertest tests
 *
 *   // Supertest version:
 *   describe('POST /api/v1/users', () => {
 *     it('should return 201 with user', async () => {
 *       userService.createUser = jest.fn().mockResolvedValue(mockUser);
 *       const res = await request(app)
 *         .post('/api/v1/users')
 *         .send({ username: 'john', email: 'john@test.com', password: 'Pass@123' });
 *       expect(res.status).toBe(201);
 *       expect(res.body.data.email).toBe('john@test.com');
 *     });
 *   });
 *
 * ─────────────────────────────────────────────────────────────────────
 * @WebMvcTest(UserController.class):
 *   SLICE TEST — only loads Spring MVC layer.
 *   Does NOT start the full application context.
 *   Does NOT connect to DB.
 *   FAST (loads in ~1-2 seconds vs full context ~8 seconds).
 *
 *   What's loaded: Controller + Security + Jackson + Validation
 *   What's NOT loaded: Services, Repositories, DB connections
 *
 * @MockBean: creates a mock and registers it as a Spring bean.
 *   Different from @Mock (Mockito only) — this integrates with Spring context.
 *   Like: jest.mock('../services/userService')
 *
 * MockMvc: Spring's HTTP test client — like supertest's request(app)
 *   No real HTTP server starts — all in-process.
 * ─────────────────────────────────────────────────────────────────────
 */
@WebMvcTest(UserController.class)
@DisplayName("UserController Tests")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;           // HTTP test client (like supertest)

    @Autowired
    private ObjectMapper objectMapper; // JSON serialize/deserialize

    @MockBean
    private UserService userService;   // Spring-managed mock (not Mockito @Mock)

    private static final String BASE_URL = "/api/v1/users";

    // ─── TEST DATA ────────────────────────────────────────────────────

    private UserResponse buildMockResponse() {
        return UserResponse.builder()
            .id("test-uuid-123")
            .username("johndoe")
            .email("john@example.com")
            .role(User.Role.USER)
            .active(true)
            .createdAt(LocalDateTime.now())
            .build();
    }

    private CreateUserRequest buildValidRequest() {
        CreateUserRequest req = new CreateUserRequest();
        req.setUsername("johndoe");
        req.setEmail("john@example.com");
        req.setPassword("Password@123");
        req.setFirstName("John");
        return req;
    }

    // ═══════════════════════════════════════════════════════════════════
    // POST /api/v1/users — Create User
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("POST /api/v1/users")
    class CreateUser {

        @Test
        @DisplayName("201 Created with valid request body")
        void createUser_validBody_returns201() throws Exception {
            // GIVEN
            given(userService.createUser(any(CreateUserRequest.class)))
                .willReturn(buildMockResponse());

            // WHEN / THEN
            mockMvc.perform(
                    post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildValidRequest()))
                        .with(csrf())
                        /*
                         * .with(csrf()): adds CSRF token automatically.
                         * Spring Security blocks POST without CSRF token by default.
                         * We disabled CSRF in SecurityConfig but still needed for MockMvc.
                         *
                         * Node.js equivalent: no CSRF needed for JWT APIs.
                         */
                )
                .andDo(print())  // print request/response to console (useful for debugging)
                .andExpect(status().isCreated())             // 201
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("john@example.com"))
                .andExpect(jsonPath("$.data.username").value("johndoe"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
            /*
             * jsonPath: JSONPath expression to navigate the response body.
             * "$.success"         → response.success
             * "$.data.email"      → response.data.email
             * "$.data.password"   → should NOT exist (security check!)
             *
             * Jest equivalent: expect(res.body.success).toBe(true)
             */
        }

        @Test
        @DisplayName("400 Bad Request with invalid email")
        void createUser_invalidEmail_returns400() throws Exception {
            CreateUserRequest badRequest = buildValidRequest();
            badRequest.setEmail("not-an-email");

            mockMvc.perform(
                    post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badRequest))
                        .with(csrf())
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.email").exists());
            // $.data.email exists = field-level error message returned
            /*
             * Validation happens BEFORE the service is even called.
             * @Valid on @RequestBody triggers Spring's validation — service is never touched.
             * Like: Joi schema failing → express-validator returning 400 before handler.
             */
        }

        @Test
        @DisplayName("400 Bad Request when username is too short")
        void createUser_shortUsername_returns400() throws Exception {
            CreateUserRequest badRequest = buildValidRequest();
            badRequest.setUsername("ab"); // min 3 chars

            mockMvc.perform(
                    post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badRequest))
                        .with(csrf())
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.username").exists());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // GET /api/v1/users/{id}
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("GET /api/v1/users/{id}")
    class GetUserById {

        @Test
        @WithMockUser(username = "test-uuid-123", roles = "ADMIN")
        @DisplayName("200 OK when user found (as ADMIN)")
        void getUser_found_returns200() throws Exception {
            /*
             * @WithMockUser: creates a fake authenticated user for the test.
             * username = "test-uuid-123" → matches the ID in the URL
             * roles = "ADMIN" → bypasses the @PreAuthorize check
             *
             * Express equivalent:
             *   req.user = { id: 'test-uuid-123', role: 'ADMIN' };
             */
            given(userService.getUserById("test-uuid-123")).willReturn(buildMockResponse());

            mockMvc.perform(get(BASE_URL + "/test-uuid-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("test-uuid-123"));
        }

        @Test
        @DisplayName("401 Unauthorized with no auth token")
        void getUser_noAuth_returns401() throws Exception {
            mockMvc.perform(get(BASE_URL + "/test-uuid-123"))
                .andExpect(status().isUnauthorized());
            /*
             * No @WithMockUser → no authentication → Spring Security returns 401.
             * Service is never called.
             */
        }

        @Test
        @WithMockUser(username = "admin", roles = "ADMIN")
        @DisplayName("404 Not Found when user doesn't exist")
        void getUser_notFound_returns404() throws Exception {
            given(userService.getUserById("nonexistent"))
                .willThrow(new UserNotFoundException("User not found with id: nonexistent"));

            mockMvc.perform(get(BASE_URL + "/nonexistent"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("User not found with id: nonexistent"));
            /*
             * UserNotFoundException is thrown by service →
             * caught by GlobalExceptionHandler → 404 response
             * The test verifies the full error handling pipeline.
             */
        }
    }
}
