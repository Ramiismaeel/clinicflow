package com.clinicflow.tenant;

import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher.MatchResult;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.clinicflow.common.error.NotFoundException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Sets {@link TenantContext} for one request and always clears it afterwards.
 * <ul>
 *   <li>{@code /api/public/{slug}/**}: the tenant with that slug; an unknown slug is a 404.
 *       Public paths ignore the {@code Authorization} header (see {@code SecurityConfig}), so a
 *       logged-in owner browsing another business's booking page gets that business.</li>
 *   <li>Everything else: the {@code tenant_id} claim of the validated access token. No token
 *       (or no claim) means no tenant.</li>
 * </ul>
 * Runs inside the security filter chain, right after the bearer token is validated. Not a Spring
 * bean on purpose: Boot would also register it as a plain servlet filter, and MVC test slices
 * would load it.
 */
public class TenantContextFilter extends OncePerRequestFilter {

    /** Access-token claim with the user's tenant id; {@code SessionIssuer} writes it. */
    public static final String TENANT_ID_CLAIM = "tenant_id";

    static final String BUSINESS_NOT_FOUND = "This business does not exist.";

    private static final RequestMatcher PUBLIC_TENANT_API = pathPattern("/api/public/{slug}/**");

    private final TenantRepository tenantRepository;
    private final HandlerExceptionResolver exceptionResolver;

    /**
     * @param exceptionResolver writes the unknown-slug 404 as a {@code ProblemDetail}, like the
     *                          security entry point does for 401
     */
    public TenantContextFilter(TenantRepository tenantRepository, HandlerExceptionResolver exceptionResolver) {
        this.tenantRepository = tenantRepository;
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        UUID tenantId;
        MatchResult publicMatch = PUBLIC_TENANT_API.matcher(request);
        if (publicMatch.isMatch()) {
            Optional<UUID> bySlug = tenantRepository.findBySlug(publicMatch.getVariables().get("slug"))
                    .map(Tenant::getId);
            if (bySlug.isEmpty()) {
                exceptionResolver.resolveException(request, response, null, new NotFoundException(BUSINESS_NOT_FOUND));
                return;
            }
            tenantId = bySlug.get();
        } else {
            tenantId = fromAccessToken();
        }

        try {
            if (tenantId != null) {
                TenantContext.set(tenantId);
            }
            chain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    /** The claim is trusted: the token's signature was already checked, and we sign every token. */
    private static UUID fromAccessToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            String claim = jwtAuth.getToken().getClaimAsString(TENANT_ID_CLAIM);
            return claim == null ? null : UUID.fromString(claim);
        }
        return null;
    }
}
