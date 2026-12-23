package com.phoneshop.service;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class PaymentGateway {
    private final Environment env;

    public PaymentGateway(Environment env) { this.env = env; }

    String account() { return env.getProperty("VIETQR_ACCOUNT", "").strip(); }
    String holder() { return env.getProperty("VIETQR_ACCOUNT_NAME", "").strip(); }
    boolean enabled() {
        return account().matches("[0-9]{6,19}") && !holder().isBlank();
    }
}