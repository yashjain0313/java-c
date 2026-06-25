package com.company.ecommerce.auth;

import com.company.ecommerce.auth.dto.request.LoginRequest;
import com.company.ecommerce.auth.dto.request.RegisterRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  INTEGRATION TEST — Full Stack Auth Flow with Real DB             ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Supertest integration test with real MongoDB
 *
 *   // Jest + Supertest + MongoMemoryServer:
 *   let mongoServer;
 *   beforeAll(async () => {
 *     mongoServer = await MongoMemoryServer.create();
 *     await mongoose.connect(mongoServer.getUri());
 *   });
 *   afterAll(() => { mongoServer.stop(); mongoose.disconnect(); });
 *
 *   it('full auth flow', async () => {
 *     // Register
 *     const regRes = await request(app).post('/api/auth/register').send({...});
 *     expect(regRes.status).toBe(201);
 *
 *     // Login
 *     const loginRes = await request(app).post('/api/auth/login').send({...});
 *     expect(loginRes.body.accessToken).toBeDefined();
 *
 *     // Access protected route
 *     const res = await request(app)
 *       .get('/api/users/me')
 *       .set('Authorization', `Bearer ${loginRes.body.accessToken}`);
 *     expect(res.status).toBe(200);
 *   });
 *
 * ─────────────────────────────────────────────────────────────────────
 * @SpringBootTest: loads FULL application context (real beans, real wiring).
 *   Heavy — use for integration tests only, not unit tests.
 *
 * @Testcontainers: manages Docker containers for this test class.
 *   Starts containers before tests, stops them after.
 *
 * @Container: declares a Docker container.
 *   PostgreSQLContainer: pulls postgres:16 image, starts it with random port.
 *   GenericContainer for Redis.
 *
 * @DynamicPropertySource: overrides application.yml properties with container URLs.
 *   Like: process.env.DATABASE_URL = container.getJdbcUrl()
 *
 * WHY Testcontainers over H2 in-memory?
 *   H2:            Fast but doesn't support PostgreSQL-specific syntax, functions, triggers
 *   Testcontainers: Real PostgreSQL — 100% production parity, catches real SQL bugs
 * ─────────────────────────────────────────────────────────────────────
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Auth Integration Tests")
class AuthIntegrationTest {

    // ─── DOCKER CONTAINERS ────────────────────────────────────────────

    @Container
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ecommerce_test")
            .withUsername("test")
            .withPassword("test");
    /*
     * Testcontainers pulls postgres:16-alpine from Docker Hub,
     * starts a real PostgreSQL container on a random port,
     * runs Flyway migrations inside it.
     *
     * This IS NOT your dev database — it's a fresh DB per test run.
     * Isolated, repeatable, no side effects.
     */

    @Container
    @SuppressWarnings("resource")
    static GenericContainer<?> redis =
        new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      postgres::getJdbcUrl);
        registry.add("spring.datasource.username",  postgres::getUsername);
        registry.add("spring.datasource.password",  postgres::getPassword);
        registry.add("spring.data.redis.host",      redis::getHost);
        registry.add("spring.data.redis.port",      () -> redis.getMappedPort(6379));
        /*
         * Override application.yml with container connection details.
         * Spring Boot uses these instead of localhost defaults.
         *
         * Node.js equivalent:
         *   process.env.DATABASE_URL = container.getConnectionString();
         *   process.env.REDIS_URL    = `redis://localhost:${container.getMappedPort(6379)}`;
         */
    }

    // ─── AUTOWIRED TEST TOOLS ─────────────────────────────────────────

    @Autowired MockMvc       mockMvc;
    @Autowired ObjectMapper  objectMapper;

    // ─── SHARED STATE ACROSS ORDERED TESTS ───────────────────────────
    static String accessToken;  // reused across test methods

    // ═══════════════════════════════════════════════════════════════════
    // TEST 1: Register
    // ═══════════════════════════════════════════════════════════════════

    @Test
    @Order(1)
    @DisplayName("POST /auth/register → 201 with tokens")
    void register_validRequest_returns201WithTokens() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("integrationuser");
        request.setEmail("integration@test.com");
        request.setPassword("TestPass@123");
        request.setFirstName("Integration");

        mockMvc.perform(
                post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andDo(print())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.data.email").value("integration@test.com"));
        /*
         * REAL HTTP request → REAL controller → REAL service → REAL PostgreSQL.
         * Flyway ran migrations → users table exists → user saved → JWT returned.
         * Full end-to-end flow in a test.
         */
    }

    @Test
    @Order(2)
    @DisplayName("POST /auth/register → 400 when email already registered")
    void register_duplicateEmail_returns400() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("anotheruser");
        request.setEmail("integration@test.com");  // same email as test 1
        request.setPassword("TestPass@123");

        mockMvc.perform(
                post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.message").value("Email already registered"));
    }

    // ═══════════════════════════════════════════════════════════════════
    // TEST 3: Login
    // ═══════════════════════════════════════════════════════════════════

    @Test
    @Order(3)
    @DisplayName("POST /auth/login → 200 with tokens")
    void login_validCredentials_returnsTokens() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("integration@test.com");
        request.setPassword("TestPass@123");

        MvcResult result = mockMvc.perform(
                post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
            .andReturn();

        // Extract token for use in subsequent tests
        String body = result.getResponse().getContentAsString();
        accessToken = objectMapper.readTree(body)
            .get("data").get("accessToken").asText();
    }

    @Test
    @Order(4)
    @DisplayName("POST /auth/login → 401 with wrong password")
    void login_wrongPassword_returns401() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("integration@test.com");
        request.setPassword("WrongPassword@999");

        mockMvc.perform(
                post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid credentials"));
        // Generic message — never "wrong password" or "user not found"
    }

    @Test
    @Order(5)
    @DisplayName("POST /auth/login → 401 with invalid email format")
    void login_invalidEmailFormat_returns400() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("not-an-email");
        request.setPassword("TestPass@123");

        mockMvc.perform(
                post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest());
    }
}
