/**
 * Requests: the owner <-> team portal. Every submission, update, plan change, claim and website
 * build becomes a numbered request (HB-2026-00042) with a message thread, a status and,
 * when done, a completion link the owner sees in their portal.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Portal Requests")
package com.hellobizusa.requests;
