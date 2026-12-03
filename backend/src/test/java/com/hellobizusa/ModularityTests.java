package com.hellobizusa;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Guards the "microservices inside one app" design: each module (identity, directory, reviews,
 * assistant, webdev, requests, notifications, insights) may only use another module's public API
 * package or the shared event contracts. Fails the build if someone reaches into another module's
 * internal package. Also writes module diagrams to target/spring-modulith-docs.
 */
class ModularityTests {
    private final ApplicationModules modules = ApplicationModules.of(HelloBizApplication.class);

    @Test
    void modulesRespectTheirBoundaries() {
        modules.verify();
    }

    @Test
    void writeModuleDocumentation() {
        new Documenter(modules).writeModulesAsPlantUml().writeIndividualModulesAsPlantUml().writeModuleCanvases();
    }
}
