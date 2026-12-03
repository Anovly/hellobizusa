/**
 * Shared kernel: security, storage, error handling, rate limiting and the event contracts
 * every module may use. In a microservice split, {@code events} becomes the message schema.
 */
@org.springframework.modulith.ApplicationModule(type = org.springframework.modulith.ApplicationModule.Type.OPEN)
package com.hellobizusa.shared;
