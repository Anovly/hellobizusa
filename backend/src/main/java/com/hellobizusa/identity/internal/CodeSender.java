package com.hellobizusa.identity.internal;

/**
 * Sends verification codes. The default implementation only logs them (development).
 * For production add an implementation backed by an SMS/email provider such as Twilio Verify,
 * annotated @Primary, and the rest of the flow stays the same.
 */
interface CodeSender {
    void sendEmailCode(String email, String code);
    void sendSmsCode(String phone, String code);
}
