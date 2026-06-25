package com.company.ecommerce.domain.user.service;

import com.company.ecommerce.domain.user.dto.request.CreateUserRequest;
import com.company.ecommerce.domain.user.dto.request.UpdateUserRequest;
import com.company.ecommerce.domain.user.dto.response.UserResponse;
import com.company.ecommerce.domain.user.entity.User;
import com.company.ecommerce.domain.user.exception.UserNotFoundException;
import com.company.ecommerce.domain.user.mapper.UserMapper;
import com.company.ecommerce.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  SERVICE IMPLEMENTATION — Where Business Logic Lives              ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Your services/userService.js
 *
 * @Service — tells Spring: "register this as a bean and manage it"
 *   Spring creates EXACTLY ONE instance of this class (Singleton).
 *   That same instance is injected everywhere it's needed.
 *   This is safe because services should be STATELESS.
 *
 * @Slf4j — Lombok creates a `log` variable automatically:
 *   private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);
 *   Use: log.info("..."), log.warn("..."), log.error("...")
 *   Node.js equivalent: const logger = require('./logger');
 *
 * @RequiredArgsConstructor — Lombok generates constructor for ALL final fields.
 *   This is CONSTRUCTOR INJECTION — the recommended way to inject dependencies.
 *
 *   WHY constructor injection over @Autowired on fields?
 *   1. Fields can be final (immutable)
 *   2. Easy to test (create with mocks: new UserServiceImpl(mockRepo, ...))
 *   3. Null dependencies caught at startup, not runtime
 *   4. No reflection magic needed
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    /*
     * DEPENDENCY INJECTION IN ACTION:
     * These are final fields — they're injected via constructor.
     *
     * @RequiredArgsConstructor generates:
     *   public UserServiceImpl(
     *       UserRepository userRepository,
     *       UserMapper userMapper,
     *       PasswordEncoder passwordEncoder) {
     *     this.userRepository = userRepository;
     *     this.userMapper     = userMapper;
     *     this.passwordEncoder = passwordEncoder;
     *   }
     *
     * Spring sees this constructor, finds matching beans, injects them.
     * You NEVER call: new UserRepository() — Spring manages creation.
     *
     * Node.js manual equivalent:
     *   class UserService {
     *     constructor(userRepository, userMapper, bcrypt) {
     *       this.userRepository = userRepository;   // you pass these in
     *     }
     *   }
     *   // Usage: new UserService(userRepo, mapper, bcrypt)
     *
     * Spring does this automatically with its IoC container.
     */
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    // ═══════════════════════════════════════════════════════════════════
    // CREATE
    // ═══════════════════════════════════════════════════════════════════

    @Override
    @Transactional
    /*
     * @Transactional wraps this ENTIRE method in a DB transaction:
     *
     *   BEGIN TRANSACTION;
     *     -- everything inside the method
     *   COMMIT;   ← if method returns normally
     *   ROLLBACK; ← if ANY RuntimeException is thrown
     *
     * Node.js equivalent (manual):
     *   const client = await pool.connect();
     *   try {
     *     await client.query('BEGIN');
     *     // ... your operations
     *     await client.query('COMMIT');
     *   } catch (e) {
     *     await client.query('ROLLBACK');
     *     throw e;
     *   } finally { client.release(); }
     *
     * Spring does ALL of this automatically with one annotation.
     * If existsByEmail() throws, if save() throws — ROLLBACK happens.
     *
     * RULE: Put @Transactional on service methods that write to DB.
     */
    public UserResponse createUser(CreateUserRequest request) {
        log.info("Creating user with email: {}", request.getEmail());

        // 1. Business rule: email must be unique
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered: " + request.getEmail());
            /*
             * This exception triggers @Transactional ROLLBACK.
             * It then bubbles up to GlobalExceptionHandler → 400 Bad Request.
             *
             * Node.js: throw new Error('Email already registered')
             * Then caught in your error handler middleware.
             */
        }

        // 2. Business rule: username must be unique
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username taken: " + request.getUsername());
        }

        // 3. Map DTO → Entity (never map directly — security risk)
        User user = userMapper.toEntity(request);
        /*
         * DTO (CreateUserRequest) → Entity (User)
         * WHY not just use User directly for the request?
         *
         * SECURITY: If you used User as the request body, a malicious
         * client could send: { "role": "ADMIN", "active": true }
         * and you'd accidentally save an admin user!
         *
         * DTOs give you EXPLICIT control over what fields are accepted.
         * Only username, email, password — nothing else.
         *
         * Express equivalent:
         *   const { username, email, password } = req.body;  // manual picking
         *   const user = new User({ username, email, password });  // safe
         */

        // 4. Hash password BEFORE saving — NEVER store plain text
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        /*
         * BCrypt hashing with cost factor 12 (configured in SecurityConfig)
         * "$2a$12$LQv3c1yqBWVHxkd0LHAkCO..." — always 60 chars
         *
         * Node.js: const hash = await bcrypt.hash(password, 12);
         *
         * BCrypt is self-salting — every call produces different hash
         * for same input. No rainbow table attacks possible.
         */

        // 5. Persist to database
        User savedUser = userRepository.save(user);
        /*
         * JPA detects: no ID set → INSERT
         * JPA detects: existing ID → UPDATE
         * Generates: INSERT INTO users (username, email, password, ...) VALUES (?, ?, ?, ...)
         *
         * Mongoose: await user.save()
         */

        log.info("User created with id: {}", savedUser.getId());

        // 6. Map Entity → Response DTO (never expose raw entity)
        return userMapper.toResponse(savedUser);
        /*
         * Entity (User) → Response DTO (UserResponse)
         *
         * WHY not return the User entity directly?
         *   → Entity has password field (never send to client!)
         *   → Entity may have lazy-loaded relations (serialization errors)
         *   → API shape should be independent of DB shape
         *
         * Express equivalent:
         *   const { password, __v, ...safeUser } = user.toObject();
         *   res.json(safeUser);
         */
    }

    // ═══════════════════════════════════════════════════════════════════
    // READ
    // ═══════════════════════════════════════════════════════════════════

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "users", key = "#id")
    /*
     * @Cacheable MAGIC:
     *   FIRST call with id="abc": executes this method, stores result in Redis
     *                              key: "users::abc"  value: UserResponse JSON
     *   SUBSEQUENT calls:          SKIPS this method entirely, returns from Redis
     *
     * Node.js manual equivalent:
     *   async getUserById(id) {
     *     const cached = await redis.get(`user:${id}`);
     *     if (cached) return JSON.parse(cached);
     *
     *     const user = await User.findById(id);
     *     await redis.setex(`user:${id}`, 1800, JSON.stringify(user));
     *     return user;
     *   }
     *
     * Spring does ALL of that with ONE annotation. No manual Redis code.
     * Cache TTL configured in RedisConfig.java.
     *
     * readOnly = true:
     *   Hibernate optimization — tells DB "this is a read, use read replica"
     *   Also disables dirty checking (no unnecessary write-back)
     */
    public UserResponse getUserById(String id) {
        log.debug("Fetching user by id: {}", id);

        User user = userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
        /*
         * Optional<User>.orElseThrow():
         *   If the Optional contains a value → return it
         *   If the Optional is empty → throw UserNotFoundException
         *
         * This is Java's SAFE null handling.
         * Mongoose equivalent:
         *   const user = await User.findById(id);
         *   if (!user) throw new NotFoundError('User not found');
         *
         * UserNotFoundException is caught by GlobalExceptionHandler → 404 response
         */

        return userMapper.toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UserNotFoundException("User not found: " + email));
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> getAllUsers(Pageable pageable) {
        /*
         * Pageable contains: pageNumber, pageSize, Sort
         * Passed in from controller: PageRequest.of(0, 20, Sort.by("createdAt").descending())
         *
         * Spring generates:
         *   SELECT * FROM users ORDER BY created_at DESC LIMIT 20 OFFSET 0
         *   + SELECT COUNT(*) FROM users  (for totalElements)
         *
         * Mongoose equivalent:
         *   const users = await User.find().skip(0).limit(20).sort({ createdAt: -1 });
         *   const total = await User.countDocuments();
         *
         * Page<UserResponse> contains:
         *   .getContent()       → List<UserResponse> (the actual data)
         *   .getTotalElements() → 150 (total count)
         *   .getTotalPages()    → 8 (ceil(150/20))
         *   .hasNext()          → true
         *   .isFirst()          → true
         */
        return userRepository.findAll(pageable)
            .map(userMapper::toResponse);
        /*
         * .map(userMapper::toResponse) transforms each User to UserResponse
         * Method reference: userMapper::toResponse = user -> userMapper.toResponse(user)
         *
         * JavaScript equivalent:
         *   users.map(user => userMapper.toResponse(user))
         */
    }

    // ═══════════════════════════════════════════════════════════════════
    // UPDATE
    // ═══════════════════════════════════════════════════════════════════

    @Override
    @Transactional
    @CachePut(value = "users", key = "#id")
    /*
     * @CachePut: ALWAYS executes the method AND updates the cache.
     * Different from @Cacheable (which skips method if cached).
     * Use @CachePut on write operations to keep cache consistent.
     */
    public UserResponse updateUser(String id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
            .orElseThrow(() -> new UserNotFoundException("User not found: " + id));

        userMapper.updateEntityFromRequest(request, user);
        /*
         * Partial update — only update non-null fields.
         * PATCH semantics: client sends only what changed.
         *
         * Mongoose equivalent:
         *   Object.assign(user, req.body);
         *   await user.save();
         */

        User updated = userRepository.save(user);
        /*
         * @Transactional makes this even smarter:
         * Hibernate DIRTY CHECKING — tracks what changed on the entity.
         * When @Transactional method exits → only generates UPDATE for changed fields.
         * No need to manually specify which fields changed.
         *
         * In practice: for @Transactional methods, you don't even need .save()
         * after modifying — Hibernate detects changes and flushes automatically.
         * Explicit .save() here for clarity.
         */

        return userMapper.toResponse(updated);
    }

    // ═══════════════════════════════════════════════════════════════════
    // DELETE
    // ═══════════════════════════════════════════════════════════════════

    @Override
    @Transactional
    @CacheEvict(value = "users", key = "#id")
    /*
     * @CacheEvict: removes the entry from cache on delete.
     * Ensures cache is consistent with DB — no stale data.
     *
     * If you don't evict: getUserById("deleted-id") returns cached stale data!
     */
    public void deleteUser(String id) {
        if (!userRepository.existsById(id)) {
            throw new UserNotFoundException("User not found: " + id);
        }

        userRepository.softDeleteById(id);
        /*
         * Soft delete: UPDATE users SET is_active = false WHERE id = ?
         *
         * NEVER hard-delete in production unless legally required.
         * Reasons:
         *   → Orders, reviews, messages reference this user — FK constraints
         *   → Audit trail for compliance (GDPR, SOX, HIPAA)
         *   → Customer support: "why was this deleted?"
         *   → Can be reversed
         *
         * Mongoose: User.findByIdAndUpdate(id, { isActive: false })
         */

        log.info("User soft-deleted: {}", id);
    }
}
