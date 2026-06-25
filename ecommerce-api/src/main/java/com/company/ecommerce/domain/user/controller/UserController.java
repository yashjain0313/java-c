package com.company.ecommerce.domain.user.controller;

import com.company.ecommerce.common.response.ApiResponse;
import com.company.ecommerce.common.response.PageResponse;
import com.company.ecommerce.domain.user.dto.request.CreateUserRequest;
import com.company.ecommerce.domain.user.dto.request.UpdateUserRequest;
import com.company.ecommerce.domain.user.dto.response.UserResponse;
import com.company.ecommerce.domain.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  CONTROLLER — HTTP Request Handler                                ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Express Router
 *
 *   // Express version of what this entire file does:
 *   const router = express.Router();
 *
 *   router.post('/',     validateBody(schema), async (req, res) => { ... });
 *   router.get('/:id',   authMiddleware, roleCheck, async (req, res) => { ... });
 *   router.get('/',      authMiddleware, adminOnly, async (req, res) => { ... });
 *   router.put('/:id',   authMiddleware, roleCheck, async (req, res) => { ... });
 *   router.delete('/:id',authMiddleware, adminOnly, async (req, res) => { ... });
 *
 *   app.use('/api/v1/users', router);
 *
 * Spring does the SAME but via annotations instead of method chaining.
 * The result is cleaner, more structured, and auto-documented.
 *
 * ─────────────────────────────────────────────────────────────────────
 * @RestController = @Controller + @ResponseBody
 *   @Controller: register as Spring MVC controller bean
 *   @ResponseBody: automatically serialize return value to JSON
 *                  (Jackson handles this — like express.json() but for responses)
 *
 * @RequestMapping("/api/v1/users") = base URL for all methods
 *   Like: app.use('/api/v1/users', router);
 *
 * CONTROLLER RESPONSIBILITY (keep it thin!):
 *   ✓ Parse HTTP request (path vars, query params, body)
 *   ✓ Call service layer
 *   ✓ Return HTTP response with correct status code
 *   ✗ NO business logic here
 *   ✗ NO database access here
 *   ✗ NO complex validations here
 * ─────────────────────────────────────────────────────────────────────
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Users", description = "User management endpoints")
public class UserController {

    private final UserService userService;
    /*
     * Depends on the INTERFACE (UserService), not the implementation (UserServiceImpl).
     * This is the Dependency Inversion Principle in action.
     * In tests: inject a mock UserService — no real DB needed.
     */

    // ═══════════════════════════════════════════════════════════════════
    // POST /api/v1/users — Create User (Public — registration)
    // ═══════════════════════════════════════════════════════════════════

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new user account")
    public ApiResponse<UserResponse> createUser(
        @Valid @RequestBody CreateUserRequest request
        /*
         * @RequestBody: deserialize the JSON body to CreateUserRequest
         *   Express equivalent: req.body (after express.json() middleware)
         *
         * @Valid: run Bean Validation constraints on the DTO
         *   If any @NotBlank, @Email, @Size etc. fail:
         *     → throws MethodArgumentNotValidException
         *     → caught by GlobalExceptionHandler → 400 Bad Request
         *     → returns { success: false, data: { "email": "Invalid email" } }
         *
         *   Express equivalent: const { error } = schema.validate(req.body);
         *                        if (error) return res.status(400).json(error);
         */
    ) {
        log.info("POST /api/v1/users → creating user: {}", request.getEmail());
        UserResponse user = userService.createUser(request);
        return ApiResponse.success("User created successfully", user);
    }

    // ═══════════════════════════════════════════════════════════════════
    // GET /api/v1/users/{id} — Get User By ID
    // ═══════════════════════════════════════════════════════════════════

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    /*
     * @PreAuthorize — Spring Security checks this BEFORE the method runs.
     *
     * Expression: "hasRole('ADMIN') or #id == authentication.principal.id"
     *   hasRole('ADMIN')  → user has ROLE_ADMIN
     *   #id               → the method parameter named "id"
     *   authentication.principal → the logged-in User object
     *   .id               → User.getId()
     *
     * Translation: "Allow if ADMIN, OR if requesting their own profile"
     *
     * Express equivalent (middleware):
     *   const selfOrAdmin = (req, res, next) => {
     *     if (req.user.role === 'ADMIN' || req.user.id === req.params.id) {
     *       return next();
     *     }
     *     return res.status(403).json({ error: 'Forbidden' });
     *   };
     *   router.get('/:id', authMiddleware, selfOrAdmin, handler);
     *
     * Spring evaluates the expression using AOP (Aspect-Oriented Programming)
     * before the method body ever executes.
     */
    @Operation(
        summary = "Get user by ID",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public ApiResponse<UserResponse> getUserById(
        @PathVariable String id
        /*
         * @PathVariable: extracts {id} from the URL path
         * Express equivalent: req.params.id
         * URL: GET /api/v1/users/550e8400-e29b-41d4-a716-446655440000
         */
    ) {
        return ApiResponse.success(userService.getUserById(id));
    }

    // ═══════════════════════════════════════════════════════════════════
    // GET /api/v1/users — Get All Users (Admin only, paginated)
    // ═══════════════════════════════════════════════════════════════════

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Get all users with pagination (Admin only)",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public ApiResponse<PageResponse<UserResponse>> getAllUsers(
        @RequestParam(defaultValue = "0")          int page,
        @RequestParam(defaultValue = "20")         int size,
        @RequestParam(defaultValue = "createdAt")  String sortBy,
        @RequestParam(defaultValue = "desc")       String sortDir
        /*
         * @RequestParam: extract query parameters from URL
         * Express equivalent: req.query.page, req.query.size
         * defaultValue: fallback if param not provided
         *
         * URL: GET /api/v1/users?page=0&size=20&sortBy=createdAt&sortDir=desc
         */
    ) {
        Sort sort = sortDir.equalsIgnoreCase("asc")
            ? Sort.by(sortBy).ascending()
            : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<UserResponse> usersPage = userService.getAllUsers(pageable);
        return ApiResponse.success(PageResponse.from(usersPage));
        /*
         * PageResponse.from(page) wraps Spring's Page object into our API-friendly format:
         * {
         *   "content": [...],
         *   "page": 0,
         *   "size": 20,
         *   "totalElements": 150,
         *   "totalPages": 8,
         *   "hasNext": true,
         *   "hasPrevious": false
         * }
         */
    }

    // ═══════════════════════════════════════════════════════════════════
    // PUT /api/v1/users/{id} — Update User
    // ═══════════════════════════════════════════════════════════════════

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    @Operation(
        summary = "Update user profile",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public ApiResponse<UserResponse> updateUser(
        @PathVariable String id,
        @Valid @RequestBody UpdateUserRequest request
    ) {
        return ApiResponse.success("User updated", userService.updateUser(id, request));
    }

    // ═══════════════════════════════════════════════════════════════════
    // DELETE /api/v1/users/{id} — Soft Delete (Admin only)
    // ═══════════════════════════════════════════════════════════════════

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Delete user (soft delete, Admin only)",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    public void deleteUser(@PathVariable String id) {
        userService.deleteUser(id);
        // Returns 204 No Content — standard for successful DELETE
        // Express: res.status(204).send()
    }
}
