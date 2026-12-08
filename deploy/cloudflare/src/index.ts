import { Container, getContainer } from "@cloudflare/containers";
import { env } from "cloudflare:workers";

// Everything the Spring Boot app reads from its environment (see backend application.yml).
const PASS_THROUGH = [
  "SPRING_PROFILES_ACTIVE", "PUBLIC_URL", "CORS_ORIGINS", "PHONE_CODES_ENABLED",
  "DATABASE_URL", "DATABASE_USERNAME", "DATABASE_PASSWORD",
  "OPENAI_API_KEY", "JWT_SECRET", "ADMIN_EMAIL", "ADMIN_PASSWORD",
  "SMTP_HOST", "SMTP_PORT", "SMTP_USERNAME", "SMTP_PASSWORD", "SMTP_AUTH", "EMAIL_FROM", "ADMIN_ALERT_EMAILS",
  "STORAGE_TYPE", "R2_ACCOUNT_ID", "R2_BUCKET", "R2_ACCESS_KEY_ID", "R2_SECRET_ACCESS_KEY", "MEDIA_PUBLIC_URL",
  "STRIPE_DOWNPAYMENT_LANDING", "STRIPE_DOWNPAYMENT_UP_TO_5", "STRIPE_DOWNPAYMENT_UP_TO_10", "STRIPE_DOWNPAYMENT_CUSTOM",
  "STRIPE_WEBHOOK_SECRET", "STRIPE_LINK_VERIFIED", "STRIPE_LINK_FEATURED", "STRIPE_LINK_FEATURED_PRO",
  "TWILIO_ACCOUNT_SID", "TWILIO_AUTH_TOKEN", "TWILIO_FROM", "LOG_VERIFICATION_CODES",
  "OTLP_TRACES_ENABLED", "OTLP_TRACES_ENDPOINT", "OTLP_METRICS_ENABLED", "OTLP_METRICS_ENDPOINT",
];

function containerEnv(): Record<string, string> {
  const e = env as unknown as Record<string, unknown>;
  const out: Record<string, string> = { DOCKER_COMPOSE_ENABLED: "false" };
  for (const k of PASS_THROUGH) if (typeof e[k] === "string" && e[k] !== "") out[k] = e[k] as string;
  return out;
}

export class HelloBizApi extends Container {
  defaultPort = 8080;                 // only the API port is reachable; actuator (8081) stays private
  sleepAfter = ((env as any).SLEEP_AFTER as string) || "30m";   // JVM cold start is ~10-20 s, so keep it warm
  envVars = containerEnv();

  override onStart() { console.log("HelloBizUSA API container started"); }
  override onError(error: unknown) { console.error("Container error", error); throw error; }
}

export default {
  async fetch(request: Request, environment: { API: DurableObjectNamespace<HelloBizApi> }): Promise<Response> {
    const url = new URL(request.url);
    if (!url.pathname.startsWith("/api/") && !url.pathname.startsWith("/media/") && url.pathname !== "/swagger-ui.html" && !url.pathname.startsWith("/v3/api-docs") && !url.pathname.startsWith("/swagger-ui/")) {
      return new Response("Not found", { status: 404 });
    }
    // One named instance (the app is a single modular monolith). Raise max_instances and use
    // getRandom() from @cloudflare/containers when you need more than one.
    const api = getContainer(environment.API, "main");
    const envVars = containerEnv();
    // Names only (never values), so the logs show which settings reach the container.
    console.log("Container settings:", Object.keys(envVars).sort().join(", "));
    // Pass the settings explicitly on every start. The JVM + first-start database setup can take
    // well over the 20 s default, so wait up to 3 minutes for port 8080.
    await api.startAndWaitForPorts({
      ports: 8080,
      startOptions: { envVars },
      cancellationOptions: { portReadyTimeoutMS: 180_000, waitInterval: 1_000 },
    });
    return api.fetch(request);
  },
};
