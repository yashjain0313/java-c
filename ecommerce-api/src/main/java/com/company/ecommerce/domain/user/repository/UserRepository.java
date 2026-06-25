package com.company.ecommerce.domain.user.repository;

import com.company.ecommerce.domain.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  REPOSITORY — The Data Access Layer                               ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * MERN EQUIVALENT: Your Mongoose Model
 *
 *   // Mongoose methods you use:
 *   User.find()                    → findAll()
 *   User.findById(id)              → findById(id)
 *   User.findOne({ email })        → findByEmail(email)
 *   User.save()                    → save(entity)
 *   User.findByIdAndUpdate(...)    → save(modified entity)
 *   User.findByIdAndDelete(...)    → deleteById(id)
 *   User.countDocuments()          → count()
 *   User.exists({ email })         → existsByEmail(email)
 *
 * Spring Data JPA gives you ALL of these for FREE
 * just by extending JpaRepository<EntityClass, IdType>
 *
 * ─────────────────────────────────────────────────────────────────────
 * JpaRepository<User, String> provides out of the box:
 *
 *   CRUD:
 *     save(user)           → INSERT if new, UPDATE if exists (Mongoose: doc.save())
 *     findById(id)         → Optional<User> (Mongoose: findById)
 *     findAll()            → List<User> (Mongoose: find({}))
 *     findAll(Pageable)    → Page<User> (Mongoose: find().skip().limit())
 *     delete(user)         → DELETE by entity
 *     deleteById(id)       → DELETE by ID
 *     existsById(id)       → boolean (Mongoose: !!await User.findById(id))
 *     count()              → long (Mongoose: countDocuments())
 *
 *   You write ZERO SQL for these — JPA generates them.
 * ─────────────────────────────────────────────────────────────────────
 *
 * WHY INTERFACE NOT CLASS?
 * Spring Data JPA generates the implementation at RUNTIME using proxies.
 * You declare WHAT you want, Spring figures out HOW to implement it.
 * This is the Repository pattern at its finest.
 */
@Repository
public interface UserRepository extends JpaRepository<User, String> {

    // ═══════════════════════════════════════════════════════════════════
    // METHOD NAME QUERIES — Spring's Superpower
    // Spring READS the method name and GENERATES the SQL query.
    // ═══════════════════════════════════════════════════════════════════

    Optional<User> findByEmail(String email);
    /*
     * Spring reads "findBy" + "Email" and generates:
     *   SELECT * FROM users WHERE email = ?
     *
     * Returns Optional<User> — Java's null-safe wrapper.
     * Optional.empty() if not found, Optional.of(user) if found.
     * Prevents NullPointerException at compile time.
     *
     * Mongoose: User.findOne({ email })
     */

    Optional<User> findByUsername(String username);
    // SELECT * FROM users WHERE username = ?

    boolean existsByEmail(String email);
    /*
     * Generates: SELECT COUNT(*) > 0 FROM users WHERE email = ?
     * Returns boolean — efficient, no need to load entire entity just to check.
     * Mongoose: await User.exists({ email })
     */

    boolean existsByUsername(String username);

    // ═══════════════════════════════════════════════════════════════════
    // JPQL QUERIES — When method names aren't expressive enough
    // JPQL = Java Persistence Query Language
    // Looks like SQL but operates on JAVA CLASSES, not table names
    // ═══════════════════════════════════════════════════════════════════

    @Query("SELECT u FROM User u WHERE u.email = :email AND u.active = true")
    Optional<User> findActiveUserByEmail(@Param("email") String email);
    /*
     * JPQL differences from SQL:
     *   "User u"    → Java class name (not "users" table)
     *   "u.email"   → Java field (not "email" column)
     *   "u.active"  → Java field (not "is_active" column)
     *
     * Hibernate translates this JPQL → real SQL:
     *   SELECT u.* FROM users u WHERE u.email = ? AND u.is_active = true
     *
     * Mongoose equivalent:
     *   User.findOne({ email, isActive: true })
     */

    @Modifying
    @Query("UPDATE User u SET u.active = false WHERE u.id = :id")
    int softDeleteById(@Param("id") String id);
    /*
     * @Modifying = this is a write operation (UPDATE/DELETE/INSERT)
     * Without @Modifying, Spring assumes SELECT — will throw exception.
     *
     * Soft delete = set active=false instead of DELETE FROM users
     * BEST PRACTICE in production: NEVER hard-delete user data.
     *   → Audit trail preserved
     *   → No foreign key cascading issues
     *   → Can be restored (GDPR compliance may require purge separately)
     *
     * Mongoose equivalent:
     *   User.findByIdAndUpdate(id, { isActive: false })
     *
     * Returns int = number of rows affected (1 = success, 0 = not found)
     */
}
