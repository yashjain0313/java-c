package com.company.ecommerce.domain.user.service;

import com.company.ecommerce.domain.user.dto.request.CreateUserRequest;
import com.company.ecommerce.domain.user.dto.request.UpdateUserRequest;
import com.company.ecommerce.domain.user.dto.response.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  SERVICE INTERFACE — The Business Logic Contract                  ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * WHY have a separate interface AND implementation class?
 * This is the question every MERN dev asks first. Let me explain:
 *
 * In Node.js you just do:
 *   // userService.js
 *   const createUser = async (data) => { ... };
 *   module.exports = { createUser };
 *
 *   // userController.js
 *   const userService = require('./userService');  // direct import
 *
 * In Java (SOLID principle — Dependency Inversion):
 *   // UserService.java (interface — the CONTRACT)
 *   UserResponse createUser(CreateUserRequest request);
 *
 *   // UserServiceImpl.java (class — the IMPLEMENTATION)
 *   @Service public class UserServiceImpl implements UserService { ... }
 *
 *   // UserController.java (depends on interface, NOT implementation)
 *   private final UserService userService;  // Spring injects UserServiceImpl
 *
 * WHY this pattern matters in real projects:
 *
 * 1. TESTABILITY:
 *    In tests: inject a mock UserService (no real DB needed)
 *    Jest equivalent: jest.mock('./userService')
 *    If controller depends on interface → you can swap in any mock
 *
 * 2. SWAPPABILITY:
 *    Want to add UserServiceV2 with different business logic?
 *    Create UserServiceV2Impl, mark it @Primary.
 *    Controller code: ZERO changes.
 *
 * 3. CLARITY:
 *    Interface = the API of your service layer.
 *    Team members see the interface and know exactly what operations exist.
 *    It's your service's documentation.
 *
 * In small projects: yes, it feels like overkill.
 * In large teams / microservices: this is what keeps code maintainable.
 */
public interface UserService {

    UserResponse createUser(CreateUserRequest request);

    UserResponse getUserById(String id);

    UserResponse getUserByEmail(String email);

    Page<UserResponse> getAllUsers(Pageable pageable);
    /*
     * Page<T> = paginated result with metadata
     * Contains: content (List<T>), totalPages, totalElements, pageNumber...
     *
     * Pageable = pagination + sorting instructions
     *   PageRequest.of(0, 20, Sort.by("createdAt").descending())
     *   = page 0, 20 per page, sorted by createdAt DESC
     *
     * Mongoose equivalent:
     *   User.find({}).skip(0).limit(20).sort({ createdAt: -1 })
     *   // + separate User.countDocuments() for total
     *
     * Spring does count + query in one call, returning a rich Page object.
     */

    UserResponse updateUser(String id, UpdateUserRequest request);

    void deleteUser(String id);
    // void = returns nothing (like Promise<void> in TypeScript)
}
