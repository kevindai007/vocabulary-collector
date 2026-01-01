package com.vocab.collector.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*") // Allow all for extension
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    /*
     * AuthFilter is already a @Component, so Spring Boot automatically registers
     * it.
     * However, we want to control the URL patterns or order if needed.
     * By default, a Bean of type Filter is registered for /*.
     * Since our AuthFilter logic internally checks paths, this is fine.
     * If we wanted to restrict it to /v1/*, we would use FilterRegistrationBean.
     * 
     * For now, creating a FilterRegistrationBean to explicitly define order/url
     * patterns is cleaner
     * to avoid double registration if we weren't careful (though @Component + Bean
     * is usually handled).
     * Actually, if it's @Component, Spring Boot registers it.
     * If we define a FilterRegistrationBean, we should disable the @Component or
     * simple registration.
     * 
     * Strategy: Keep @Component on Filter for injection simplicity, but use
     * FilterRegistrationBean
     * to explicitly map it preventing default registration if we wanted specific
     * paths.
     * But since we have logic inside filter, default registration is OK.
     */
}
