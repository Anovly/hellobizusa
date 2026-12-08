package com.hellobizusa;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts the whole app against a real Postgres + pgvector (Docker required) and runs Flyway
 * migrations, including the seed listings. No OpenAI calls are made.
 */
@SpringBootTest(properties = {
    "hellobiz.assistant.reindex-on-startup=false",
    "hellobiz.admin.email=admin@test.local",
    "hellobiz.admin.password=admin-password-123",
    "hellobiz.directory.listing-files-on-startup=false",
    "hellobiz.stripe.webhook-secret=whsec_test_secret",
    "spring.mail.host="   // never send real email from tests, even if .env points at Mailpit (codes go to the log)
})
@AutoConfigureMockMvc
class ApiIntegrationTest {

    // Started once and left running until the JVM exits (Testcontainers removes it afterwards).
    // Using @Container would stop it before Spring closes its connection pool, which caused
    // "Failed to validate connection" warnings and a 30-second shutdown wait.
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
        DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"));

    static { postgres.start(); }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void seededDirectoryIsPublic() throws Exception {
        mvc.perform(get("/api/businesses").param("state", "AZ"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(30)));
        mvc.perform(get("/api/stats"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.registeredBusinesses", greaterThanOrEqualTo(70)));
    }

    @Test
    void reviewsShowCountButNoStarsBelowThreshold() throws Exception {
        JsonNode page = json.readTree(mvc.perform(get("/api/businesses").param("state", "AZ").param("size", "1"))
            .andReturn().getResponse().getContentAsString());
        String id = page.path("content").get(0).path("id").asText();
        mvc.perform(post("/api/reviews/" + id).header("X-Device-Id", "device-test-0000000001")
                .contentType(MediaType.APPLICATION_JSON).content("{\"stars\":5}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.count", is(1)))
            .andExpect(jsonPath("$.showStars", is(false)));
    }

    @Test
    void ownerAreaNeedsLoginAndStepUpVerification() throws Exception {
        mvc.perform(get("/api/owner/businesses")).andExpect(status().isUnauthorized());

        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"owner@test.local\",\"password\":\"password-123\",\"fullName\":\"Test Owner\",\"phone\":\"602-555-0100\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).path("token").asText();

        // Requests need fresh email + phone codes first.
        mvc.perform(post("/api/owner/requests").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"GENERAL\",\"title\":\"Hello\",\"body\":\"Please update my hours\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void stripeWebhookSwitchesThePlan() throws Exception {
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"payer@test.local\",\"password\":\"password-123\",\"fullName\":\"Paying Owner\",\"phone\":\"602-555-0101\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).path("token").asText();

        String paid = "{\"id\":\"evt_test_paid\",\"type\":\"checkout.session.completed\",\"data\":{\"object\":{"
            + "\"mode\":\"subscription\",\"payment_status\":\"paid\",\"amount_subtotal\":1900,\"amount_total\":1710,"
            + "\"customer\":\"cus_test\",\"subscription\":\"sub_test\",\"customer_details\":{\"email\":\"Payer@test.local\"}}}}";
        // A wrong signature is refused.
        mvc.perform(post("/api/stripe/webhook").contentType(MediaType.APPLICATION_JSON)
                .header("Stripe-Signature", "t=" + (System.currentTimeMillis() / 1000) + ",v1=00ff").content(paid))
            .andExpect(status().isBadRequest());
        // A correctly signed payment switches the plan (matched by email, price before the discount).
        mvc.perform(post("/api/stripe/webhook").contentType(MediaType.APPLICATION_JSON)
                .header("Stripe-Signature", stripeSignature(paid)).content(paid))
            .andExpect(status().isOk()).andExpect(jsonPath("$.result", is("plan set to VERIFIED")));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$.plan", is("VERIFIED")));
        // Stripe may send the same event twice.
        mvc.perform(post("/api/stripe/webhook").contentType(MediaType.APPLICATION_JSON)
                .header("Stripe-Signature", stripeSignature(paid)).content(paid))
            .andExpect(jsonPath("$.result", is("already handled")));
        // Cancelling the subscription puts the owner back on Free.
        String ended = "{\"id\":\"evt_test_ended\",\"type\":\"customer.subscription.deleted\",\"data\":{\"object\":{\"id\":\"sub_test\",\"status\":\"canceled\"}}}";
        mvc.perform(post("/api/stripe/webhook").contentType(MediaType.APPLICATION_JSON)
                .header("Stripe-Signature", stripeSignature(ended)).content(ended))
            .andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(jsonPath("$.plan", is("FREE")));
    }

    private static String stripeSignature(String payload) throws Exception {
        long t = System.currentTimeMillis() / 1000;
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec("whsec_test_secret".getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] sig = mac.doFinal((t + "." + payload).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return "t=" + t + ",v1=" + java.util.HexFormat.of().formatHex(sig);
    }

    @Test
    void adminAreaRejectsOwners() throws Exception {
        mvc.perform(get("/api/admin/stats")).andExpect(status().isUnauthorized());
        String body = mvc.perform(post("/api/auth/admin/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.local\",\"password\":\"admin-password-123\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).path("token").asText();
        mvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
    }

    @Test
    void authSettingsArePublic() throws Exception {
        // Phone codes default to on; production turns them off with PHONE_CODES_ENABLED=false.
        mvc.perform(get("/api/auth/settings"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.phoneCodes").value(true));
    }

    @Test
    void passwordEndpoints() throws Exception {
        // Forgot password never reveals whether an email has an account.
        mvc.perform(post("/api/auth/password/forgot").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@test.local\"}"))
            .andExpect(status().isNoContent());
        // Wrong codes are refused.
        mvc.perform(post("/api/auth/password/reset").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@test.local\",\"emailCode\":\"123456\",\"phoneCode\":\"123456\",\"newPassword\":\"new-password-123\"}"))
            .andExpect(status().isBadRequest());
        // Changing a password needs a signed-in account.
        mvc.perform(post("/api/auth/password/change").contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"x\",\"newPassword\":\"new-password-123\"}"))
            .andExpect(status().isUnauthorized());

        // Admin (no phone, so no step-up) changes password: new token works, old token is signed out.
        String body = mvc.perform(post("/api/auth/admin/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.local\",\"password\":\"admin-password-123\"}"))
            .andReturn().getResponse().getContentAsString();
        String oldToken = json.readTree(body).path("token").asText();
        Thread.sleep(1100);   // tokens carry whole-second timestamps
        String changed = mvc.perform(post("/api/auth/password/change").header("Authorization", "Bearer " + oldToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"admin-password-123\",\"newPassword\":\"admin-password-456\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String newToken = json.readTree(changed).path("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + newToken)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + oldToken)).andExpect(status().isUnauthorized());
        // put it back for the other tests
        mvc.perform(post("/api/auth/password/change").header("Authorization", "Bearer " + newToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"admin-password-456\",\"newPassword\":\"admin-password-123\"}"))
            .andExpect(status().isOk());
    }

    private String adminToken() throws Exception {
        String body = mvc.perform(post("/api/auth/admin/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.local\",\"password\":\"admin-password-123\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("token").asText();
    }

    @Test
    void contactMessagesAreSavedAndAdminsCanUpdateThem() throws Exception {
        mvc.perform(post("/api/contact").contentType(MediaType.APPLICATION_JSON)
                .content("{\"kind\":\"CONTACT\",\"topic\":\"Partnership\",\"name\":\"Test Person\",\"email\":\"Form.Test@Example.com\",\"preferredContact\":\"EMAIL\",\"message\":\"Hello from the test\"}"))
            .andExpect(status().isOk());
        String token = adminToken();
        JsonNode list = json.readTree(mvc.perform(get("/api/admin/contact-messages").param("q", "form.test").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        JsonNode first = list.path("content").get(0);
        org.junit.jupiter.api.Assertions.assertEquals("NEW", first.path("status").asText());
        org.junit.jupiter.api.Assertions.assertEquals("form.test@example.com", first.path("email").asText());
        String id = first.path("id").asText();
        mvc.perform(put("/api/admin/contact-messages/" + id).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONTACTED\",\"adminNotes\":\"Called back\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("CONTACTED"))).andExpect(jsonPath("$.adminNotes", is("Called back")));
        mvc.perform(put("/api/admin/contact-messages/" + id).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"NOPE\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/contact-messages")).andExpect(status().isUnauthorized());
    }

    @Test
    void websiteRequestsAreSavedAndAdminsCanUpdateThem() throws Exception {
        String sent = mvc.perform(post("/api/webdev/requests").contentType(MediaType.APPLICATION_JSON)
                .content("{\"packageCode\":\"LANDING\",\"need\":\"NEW_WEBSITE\",\"businessName\":\"Test Bakery\",\"contactName\":\"Test Owner\",\"email\":\"bakery@example.com\",\"city\":\"Phoenix\",\"state\":\"az\",\"timeline\":\"Within a month\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("NEW"))).andExpect(jsonPath("$.state", is("AZ")))
            .andReturn().getResponse().getContentAsString();
        String id = json.readTree(sent).path("id").asText();
        String token = adminToken();
        mvc.perform(get("/api/admin/website-requests").param("status", "OPEN").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)));
        mvc.perform(put("/api/admin/website-requests/" + id).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DEPOSIT_PAID\",\"adminNotes\":\"Stripe payment received\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status", is("DEPOSIT_PAID")));
        mvc.perform(get("/api/admin/website-requests/" + id).header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.adminNotes", is("Stripe payment received"))).andExpect(jsonPath("$.businessName", is("Test Bakery")));
    }
}
