package com.company.ecommerce.domain.user.service;

import com.company.ecommerce.domain.user.dto.request.CreateUserRequest;
import com.company.ecommerce.domain.user.dto.response.UserResponse;
import com.company.ecommerce.domain.user.entity.User;
import com.company.ecommerce.domain.user.exception.UserNotFoundException;
import com.company.ecommerce.domain.user.mapper.UserMapper;
import com.company.ecommerce.domain.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  UNIT TEST — UserServiceImpl                                      ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Jest unit test for your userService.js
 *
 *   // Jest version of what this file does:
 *   jest.mock('../repositories/userRepository');
 *   jest.mock('bcrypt');
 *
 *   describe('UserService', () => {
 *     describe('createUser', () => {
 *       it('should create user successfully', async () => {
 *         userRepository.existsByEmail.mockResolvedValue(false);
 *         userRepository.save.mockResolvedValue(mockUser);
 *         const result = await userService.createUser(mockRequest);
 *         expect(result.email).toBe(mockRequest.email);
 *       });
 *
 *       it('should throw if email exists', async () => {
 *         userRepository.existsByEmail.mockResolvedValue(true);
 *         await expect(userService.createUser(mockRequest))
 *           .rejects.toThrow('Email already registered');
 *       });
 *     });
 *   });
 *
 * ─────────────────────────────────────────────────────────────────────
 * @ExtendWith(MockitoExtension.class): activates Mockito for this test.
 *   Like: jest.mock() but framework-level.
 *
 * @Mock: creates a mock of the class (no real implementation runs).
 *   Like: jest.fn() wrapping all methods.
 *
 * @InjectMocks: creates real UserServiceImpl and injects @Mock fields.
 *   Like: new UserService(mockRepo, mockMapper, mockEncoder)
 *
 * UNIT TESTS: NO database, NO Spring context, NO HTTP.
 * Fast (milliseconds), isolated, test ONE class at a time.
 *
 * BDD (Behavior-Driven Development) style with given/when/then:
 *   given(...):  setup mocks and data  ← Arrange
 *   when  (...): call the method       ← Act
 *   then  (...): assert results        ← Assert
 * ─────────────────────────────────────────────────────────────────────
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserService Unit Tests")
class UserServiceImplTest {

    @Mock private UserRepository  userRepository;
    @Mock private UserMapper      userMapper;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    // ─── TEST DATA ────────────────────────────────────────────────────

    private CreateUserRequest validRequest;
    private User              mockUser;
    private UserResponse      mockResponse;

    @BeforeEach
        // Runs before EACH test — like Jest's beforeEach
    void setUp() {
        validRequest = new CreateUserRequest();
        validRequest.setUsername("johndoe");
        validRequest.setEmail("john@example.com");
        validRequest.setPassword("Password@123");
        validRequest.setFirstName("John");
        validRequest.setLastName("Doe");

        mockUser = User.builder()
            .id("user-uuid-123")
            .username("johndoe")
            .email("john@example.com")
            .password("$2a$12$hashedpassword")
            .role(User.Role.USER)
            .active(true)
            .build();

        mockResponse = UserResponse.builder()
            .id("user-uuid-123")
            .username("johndoe")
            .email("john@example.com")
            .role(User.Role.USER)
            .build();
    }

    // ═══════════════════════════════════════════════════════════════════
    // createUser tests
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("createUser()")
    class CreateUser {
        /*
         * @Nested: groups related tests — like Jest's nested describe blocks
         *
         * describe('createUser', () => { ... }) in Jest
         */

        @Test
        @DisplayName("Should create user and return response when valid input")
        void createUser_validInput_returnsUserResponse() {
            // GIVEN — Arrange mocks
            given(userRepository.existsByEmail(anyString())).willReturn(false);
            given(userRepository.existsByUsername(anyString())).willReturn(false);
            given(userMapper.toEntity(any(CreateUserRequest.class))).willReturn(mockUser);
            given(passwordEncoder.encode(anyString())).willReturn("$2a$12$hashedpassword");
            given(userRepository.save(any(User.class))).willReturn(mockUser);
            given(userMapper.toResponse(any(User.class))).willReturn(mockResponse);
            /*
             * given(...).willReturn(...) = jest.fn().mockResolvedValue(...)
             * BDD-style mocking — reads like English.
             *
             * any(CreateUserRequest.class) = Jest's expect.any(CreateUserRequest)
             * anyString() = Jest's expect.any(String)
             */

            // WHEN — Act
            UserResponse result = userService.createUser(validRequest);

            // THEN — Assert
            assertThat(result).isNotNull();
            assertThat(result.getEmail()).isEqualTo("john@example.com");
            assertThat(result.getUsername()).isEqualTo("johndoe");
            /*
             * assertThat(value).isEqualTo(expected)
             * Jest equivalent: expect(result.email).toBe('john@example.com')
             *
             * AssertJ's fluent API reads naturally.
             * More powerful than assertEquals(expected, actual) — clearer error messages.
             */

            // Verify interactions
            then(userRepository).should(times(1)).save(any(User.class));
            then(passwordEncoder).should(times(1)).encode("Password@123");
            /*
             * Verify that these methods were called as expected.
             * Jest equivalent:
             *   expect(userRepository.save).toHaveBeenCalledTimes(1);
             *   expect(bcrypt.hash).toHaveBeenCalledWith('Password@123', 12);
             */
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when email already exists")
        void createUser_emailExists_throwsException() {
            // GIVEN
            given(userRepository.existsByEmail("john@example.com")).willReturn(true);

            // WHEN / THEN — expect exception
            assertThatThrownBy(() -> userService.createUser(validRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email already registered");
            /*
             * assertThatThrownBy: execute lambda, expect it to throw.
             * Jest equivalent:
             *   await expect(userService.createUser(req))
             *     .rejects.toThrow('Email already registered');
             */

            // Verify save() was NEVER called (no user should be persisted)
            then(userRepository).should(never()).save(any());
            /*
             * never() = jest.expect(fn).not.toHaveBeenCalled()
             */
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when username is taken")
        void createUser_usernameTaken_throwsException() {
            // GIVEN
            given(userRepository.existsByEmail(anyString())).willReturn(false);
            given(userRepository.existsByUsername("johndoe")).willReturn(true);

            // WHEN / THEN
            assertThatThrownBy(() -> userService.createUser(validRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Username taken");

            then(userRepository).should(never()).save(any());
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // getUserById tests
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("getUserById()")
    class GetUserById {

        @Test
        @DisplayName("Should return user when found")
        void getUserById_exists_returnsUser() {
            // GIVEN
            given(userRepository.findById("user-uuid-123")).willReturn(Optional.of(mockUser));
            given(userMapper.toResponse(mockUser)).willReturn(mockResponse);

            // WHEN
            UserResponse result = userService.getUserById("user-uuid-123");

            // THEN
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo("user-uuid-123");
        }

        @Test
        @DisplayName("Should throw UserNotFoundException when not found")
        void getUserById_notFound_throwsException() {
            // GIVEN
            given(userRepository.findById("nonexistent")).willReturn(Optional.empty());
            /*
             * Optional.empty() = null in Mongoose terms
             * Mocking "not found" scenario.
             */

            // WHEN / THEN
            assertThatThrownBy(() -> userService.getUserById("nonexistent"))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("User not found with id: nonexistent");
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    // deleteUser tests
    // ═══════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("deleteUser()")
    class DeleteUser {

        @Test
        @DisplayName("Should soft-delete user when found")
        void deleteUser_exists_softDeletes() {
            // GIVEN
            given(userRepository.existsById("user-uuid-123")).willReturn(true);

            // WHEN
            userService.deleteUser("user-uuid-123");

            // THEN — verify soft delete method was called, NOT deleteById
            then(userRepository).should().softDeleteById("user-uuid-123");
            then(userRepository).should(never()).deleteById(any());
        }

        @Test
        @DisplayName("Should throw when user not found")
        void deleteUser_notFound_throwsException() {
            given(userRepository.existsById("ghost")).willReturn(false);

            assertThatThrownBy(() -> userService.deleteUser("ghost"))
                .isInstanceOf(UserNotFoundException.class);
        }
    }
}
