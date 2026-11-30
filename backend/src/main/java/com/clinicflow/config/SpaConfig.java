package com.clinicflow.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Serves the React build from {@code classpath:/static/} (copied there by the deploy workflow).
 * Unknown paths fall back to {@code index.html}, so React Router handles deep links like
 * {@code /app/bookings} and {@code /b/bloom-salon}.
 * Missing files (last path segment has an extension, e.g. {@code /assets/old.js}) stay a 404.
 * Backend paths never fall back: an unknown {@code /api/...} or {@code /actuator/...} path stays a 404.
 * {@code /} itself is forwarded to {@code index.html} by Spring Boot's welcome page handling.
 * Controllers have their own, more specific mappings and are not affected.
 */
@Configuration
public class SpaConfig implements WebMvcConfigurer {

    private static final String STATIC_LOCATION = "classpath:/static/";
    private static final String INDEX_HTML = "index.html";

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations(STATIC_LOCATION)
                // No caching chain: it would store one entry per requested path (incl. every
                // fallback deep link), so random URLs from bots would grow memory without limit.
                .resourceChain(false)
                .addResolver(new SpaFallbackResourceResolver());
    }

    private static final class SpaFallbackResourceResolver extends PathResourceResolver {

        @Override
        protected Resource getResource(String resourcePath, Resource location) throws IOException {
            if (isBackendPath(resourcePath)) {
                return null;
            }
            // super checks that the file exists, is readable and lies inside the static folder.
            Resource requested = super.getResource(resourcePath, location);
            if (requested != null) {
                return requested;
            }
            // A missing file like /assets/index-abc123.js (stale after a deploy) stays a 404:
            // answering it with index.html would make the browser run HTML as JavaScript.
            return hasFileExtension(resourcePath) ? null : super.getResource(INDEX_HTML, location);
        }

        /** True for "api", "api/...", "actuator" and "actuator/...": these never fall back to index.html. */
        private static boolean isBackendPath(String resourcePath) {
            return resourcePath.equals("api") || resourcePath.startsWith("api/")
                    || resourcePath.equals("actuator") || resourcePath.startsWith("actuator/");
        }

        /** True for "assets/app.js" or "favicon.ico", false for React routes like "app/bookings". */
        private static boolean hasFileExtension(String resourcePath) {
            String lastSegment = resourcePath.substring(resourcePath.lastIndexOf('/') + 1);
            return lastSegment.contains(".");
        }
    }
}
