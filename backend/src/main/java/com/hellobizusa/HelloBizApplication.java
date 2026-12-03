package com.hellobizusa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * HelloBizUSA runs as one application, built as separate modules
 * (identity, directory, reviews, assistant, webdev, insights).
 * Modules talk only through their public API interfaces and events in
 * {@code shared.events}, so each one can later become its own service.
 * {@code ModularityTests} fails the build if a module reaches into another's internals.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
public class HelloBizApplication {
    public static void main(String[] args) {
        SpringApplication.run(HelloBizApplication.class, args);
    }
}
