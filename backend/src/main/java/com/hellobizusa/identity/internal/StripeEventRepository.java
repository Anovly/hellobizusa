package com.hellobizusa.identity.internal;

import org.springframework.data.jpa.repository.JpaRepository;

interface StripeEventRepository extends JpaRepository<StripeEvent, String> {}
