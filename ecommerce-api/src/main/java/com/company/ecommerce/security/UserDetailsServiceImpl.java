package com.company.ecommerce.security;

import com.company.ecommerce.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ╔═══════════════════════════════════════════════════════════════════╗
 * ║  USER DETAILS SERVICE — The Bridge Between Security & Database    ║
 * ╚═══════════════════════════════════════════════════════════════════╝
 *
 * This is the implementation of Spring Security's UserDetailsService interface.
 * It answers ONE question: "Given an identifier (email), load the user"
 *
 * Spring Security calls this in two scenarios:
 *   1. During login: to verify credentials
 *   2. In JwtAuthFilter: to load user for authenticated requests
 *
 * MERN EQUIVALENT: Your Passport.js strategy's verify callback
 *
 *   // Passport JWT strategy:
 *   passport.use(new JwtStrategy(opts, async (jwtPayload, done) => {
 *     try {
 *       const user = await User.findById(jwtPayload.id);
 *       if (!user) return done(null, false);
 *       return done(null, user);    // user attached to req.user
 *     } catch (err) {
 *       return done(err, false);
 *     }
 *   }));
 *
 * Spring's version: our User class already implements UserDetails,
 * so we just return it directly — no adapter needed.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        /*
         * The method is named "loadUserByUsername" (Spring Security convention),
         * but we use EMAIL as the identifier.
         * "username" in Spring Security just means "unique identifier" —
         * not necessarily the username field in your DB.
         *
         * This is configured in SecurityConfig via:
         *   authenticationProvider.setUserDetailsService(this);
         *
         * Spring Security then calls this method with whatever identifier
         * the user provided during login (we pass email from LoginRequest).
         */
        return userRepository.findByEmail(email)
            .orElseThrow(() -> {
                log.warn("User not found during authentication: {}", email);
                return new UsernameNotFoundException(
                    "User not found: " + email
                    /*
                     * SECURITY NOTE:
                     * UsernameNotFoundException is internally caught by Spring Security.
                     * It's converted to BadCredentialsException before reaching client.
                     * So this message NEVER reaches the API response.
                     * Spring Security hides whether it's "email not found" or "wrong password"
                     * — both become "Bad credentials" to the client.
                     */
                );
            });
        /*
         * Our User class implements UserDetails (see User.java).
         * So we return the User entity directly — Spring Security can use it
         * via the UserDetails interface methods we implemented.
         *
         * No adapter/wrapper needed — this is why we implemented UserDetails on User.
         */
    }
}
