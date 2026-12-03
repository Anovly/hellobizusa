/**
 * Reviews: 1–5 star ratings. Uses plain JDBC (JdbcClient) instead of JPA.
 * Keeps its own list of reviewable businesses, fed by directory events, so it never calls the directory.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Reviews")
package com.hellobizusa.reviews;
