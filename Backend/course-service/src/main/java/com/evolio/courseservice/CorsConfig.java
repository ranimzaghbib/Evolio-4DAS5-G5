package com.evolio.courseservice;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Lets the frontend pages read the courses.
// "null" is the origin of an HTML file opened directly from disk (development only).
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/courses/**")
                .allowedOriginPatterns("null", "http://localhost:[*]")
                .allowedMethods("GET");
        registry.addMapping("/api/categories/**")
                .allowedOriginPatterns("null", "http://localhost:[*]")
                .allowedMethods("GET");
    }
}
