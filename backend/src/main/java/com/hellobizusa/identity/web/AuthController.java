package com.hellobizusa.identity.web;

import com.hellobizusa.identity.OwnerView;
import com.hellobizusa.identity.internal.IdentityService;
import com.hellobizusa.shared.ClientInfo;
import com.hellobizusa.shared.CurrentUser;
import com.hellobizusa.shared.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;

/** Sign up, sign in (owners and admins), profile and email/phone verification. */
@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final IdentityService identity;
    private final RateLimiter limiter;

    AuthController(IdentityService identity, RateLimiter limiter) {
        this.identity = identity;
        this.limiter = limiter;
    }

    record RegisterRequest(@NotBlank @Email String email,
                           @NotBlank @Size(min = 8, max = 72, message = "Use 8 to 72 characters") String password,
                           @NotBlank @Size(max = 120) String fullName,
                           @NotBlank @Pattern(regexp = "[0-9()+\\-. ]{10,20}", message = "Enter a valid phone number") String phone) {}

    record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    record ProfileRequest(@Size(max = 120) String fullName,
                          @Pattern(regexp = "[0-9()+\\-. ]{10,20}", message = "Enter a valid phone number") String phone) {}

    record CodeRequest(@NotBlank String channel) {}

    record ConfirmRequest(@NotBlank String channel, @NotBlank @Pattern(regexp = "\\d{6}") String code) {}

    record ConfirmBothRequest(@NotBlank @Pattern(regexp = "\\d{6}") String emailCode,
                              @Pattern(regexp = "^$|\\d{6}") String phoneCode) {}   // optional while phone codes are off

    record ChangePasswordRequest(@NotBlank String currentPassword,
                                 @NotBlank @Size(min = 8, max = 72, message = "Use 8 to 72 characters") String newPassword) {}

    record ForgotRequest(@NotBlank @Email String email) {}

    record ResetRequest(@NotBlank @Email String email,
                        @NotBlank @Pattern(regexp = "\\d{6}", message = "Enter the 6-digit code") String emailCode,
                        @Pattern(regexp = "^$|\\d{6}", message = "Enter the 6-digit code") String phoneCode,
                        @NotBlank @Size(min = 8, max = 72, message = "Use 8 to 72 characters") String newPassword) {}

    @PostMapping("/register")
    IdentityService.Session register(@Valid @RequestBody RegisterRequest r, HttpServletRequest http) {
        limiter.check("register:" + ClientInfo.ip(http), 5, 3600);
        return identity.register(r.email(), r.password(), r.fullName(), r.phone());
    }

    @PostMapping("/login")
    IdentityService.Session login(@Valid @RequestBody LoginRequest r, HttpServletRequest http) {
        limiter.check("login:" + ClientInfo.ip(http), 10, 600);
        return identity.login(r.email(), r.password(), false);
    }

    /** Admin portal sign-in: same accounts, but only ADMIN role is accepted. */
    @PostMapping("/admin/login")
    IdentityService.Session adminLogin(@Valid @RequestBody LoginRequest r, HttpServletRequest http) {
        limiter.check("admin-login:" + ClientInfo.ip(http), 5, 600);
        return identity.login(r.email(), r.password(), true);
    }

    @GetMapping("/me")
    OwnerView me() {
        return identity.me(CurrentUser.require());
    }

    @PutMapping("/me")
    OwnerView updateProfile(@Valid @RequestBody ProfileRequest r) {
        return identity.updateProfile(CurrentUser.require(), r.fullName(), r.phone());
    }

    /** Public: tells the website whether phone codes are on (PHONE_CODES_ENABLED). */
    @GetMapping("/settings")
    java.util.Map<String, Boolean> settings() { return java.util.Map.of("phoneCodes", identity.phoneCodesEnabled()); }

    @PostMapping("/verify/send")
    void sendCode(@Valid @RequestBody CodeRequest r) {
        java.util.UUID id = CurrentUser.require();
        limiter.check("code:" + id, 5, 3600);
        identity.sendCode(id, r.channel());
    }

    /** Step-up: send codes to both email and phone before uploading or submitting a request. */
    @PostMapping("/verify/send-both")
    void sendBoth() {
        java.util.UUID id = CurrentUser.require();
        limiter.check("code:" + id, 6, 3600);
        identity.sendBothCodes(id);
    }

    @PostMapping("/verify/confirm-both")
    OwnerView confirmBoth(@Valid @RequestBody ConfirmBothRequest r) {
        java.util.UUID id = CurrentUser.require();
        limiter.check("confirm:" + id, 10, 600);
        return identity.confirmBothCodes(id, r.emailCode(), r.phoneCode());
    }

    /** Signed in: change password. Returns a new token for this device; other devices are signed out. */
    @PostMapping("/password/change")
    IdentityService.Session changePassword(@Valid @RequestBody ChangePasswordRequest r) {
        java.util.UUID id = CurrentUser.require();
        limiter.check("pwchange:" + id, 5, 3600);
        return identity.changePassword(id, r.currentPassword(), r.newPassword());
    }

    /** Forgot password, step 1. Always answers 204, whether or not the email has an account. */
    @PostMapping("/password/forgot")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    void forgot(@Valid @RequestBody ForgotRequest r, HttpServletRequest http) {
        limiter.check("pwforgot:" + ClientInfo.ip(http), 5, 3600);
        limiter.check("pwforgot:" + r.email().trim().toLowerCase(), 3, 3600);
        identity.startPasswordReset(r.email());
    }

    /** Forgot password, step 2: email code (+ phone code when the account has a phone) and the new password. */
    @PostMapping("/password/reset")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    void reset(@Valid @RequestBody ResetRequest r, HttpServletRequest http) {
        limiter.check("pwreset:" + ClientInfo.ip(http), 10, 3600);
        identity.finishPasswordReset(r.email(), r.emailCode(), r.phoneCode(), r.newPassword());
    }

    @PostMapping("/verify/confirm")
    OwnerView confirm(@Valid @RequestBody ConfirmRequest r) {
        return identity.confirmCode(CurrentUser.require(), r.channel(), r.code());
    }
}
