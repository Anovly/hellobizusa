package com.hellobizusa.shared.web;

import com.hellobizusa.shared.AppProperties;
import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves locally stored uploads at /media/** (only used with hellobiz.storage.type=local). */
@Configuration
class WebConfig implements WebMvcConfigurer {
    private final AppProperties props;

    WebConfig(AppProperties props) { this.props = props; }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!"r2".equals(props.storage().type())) {
            String dir = Path.of(props.storage().dir()).toAbsolutePath().normalize().toUri().toString();
            registry.addResourceHandler("/media/**").addResourceLocations(dir);
        }
    }
}
