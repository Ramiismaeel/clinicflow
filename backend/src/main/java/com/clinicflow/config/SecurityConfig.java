package com.clinicflow.config;

import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.servlet.HandlerExceptionResolver;

import com.clinicflow.tenant.TenantContextFilter;
import com.clinicflow.tenant.TenantRepository;

/**
 * Stateless API secured by our own HS256 access tokens (ADR-004, ADR-007).
 * <ul>
 *   <li>Public API: {@code /api/auth/**}, {@code /api/public/**}, {@code /api/slugs/**}.
 *       Do not add endpoints that need a logged-in user under these paths. Every
 *       {@code /api/public/**} path starts with the business slug ({@code /api/public/{slug}/...}),
 *       which sets the tenant (see {@code TenantContextFilter}).</li>
 *   <li>Every other {@code /api/**} path needs a valid token, also unknown ones (401, not 404).</li>
 *   <li>Everything else (static files, SPA routes, {@code /actuator/health}) is public. Other
 *       actuator endpoints are not exposed at all.</li>
 * </ul>
 * CSRF protection is off: the API authenticates only with the {@code Authorization} header, which
 * a browser never attaches on its own, so a forged cross-site request carries no credentials.
 * CF-31's refresh cookie is limited by {@code SameSite=Strict} and its path (ADR-004).
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    private static final RequestMatcher PUBLIC_API = new OrRequestMatcher(
            pathPattern("/api/auth/**"),
            pathPattern("/api/public/**"),
            pathPattern("/api/slugs/**"));

    /**
     * @param exceptionResolver MVC's resolver, so 401/403 from the filter chain are written by
     *                          {@code GlobalExceptionHandler} as {@code ProblemDetail}, like every
     *                          other error
     */
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver,
            TenantRepository tenantRepository) throws Exception {

        AuthenticationEntryPoint entryPoint =
                (request, response, ex) -> exceptionResolver.resolveException(request, response, null, ex);
        AccessDeniedHandler accessDeniedHandler =
                (request, response, ex) -> exceptionResolver.resolveException(request, response, null, ex);

        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_API).permitAll()
                        // Error dispatches are authorized too; without this a 500 would turn into a 401.
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults())
                        .bearerTokenResolver(bearerTokenResolver())
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                // After the token is validated, so the tenant comes from a verified claim (ADR-001).
                .addFilterAfter(new TenantContextFilter(tenantRepository, exceptionResolver),
                        BearerTokenAuthenticationFilter.class)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    /**
     * Ignores the {@code Authorization} header on public endpoints. Otherwise a stale or expired
     * token that the SPA still sends would turn a login or registration into a 401.
     */
    private static BearerTokenResolver bearerTokenResolver() {
        DefaultBearerTokenResolver headerOnly = new DefaultBearerTokenResolver();
        return request -> PUBLIC_API.matches(request) ? null : headerOnly.resolve(request);
    }
}
