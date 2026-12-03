package com.hellobizusa.identity.internal;

import com.hellobizusa.shared.AppProperties;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the first admin from HELLOBIZ_ADMIN_EMAIL / HELLOBIZ_ADMIN_PASSWORD if it does not exist yet. */
@Component
class AdminBootstrap implements ApplicationRunner {
    private final IdentityService identity;
    private final AppProperties props;

    AdminBootstrap(IdentityService identity, AppProperties props) {
        this.identity = identity;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (props.admin() != null) identity.ensureAdmin(props.admin().email(), props.admin().password());
    }
}
