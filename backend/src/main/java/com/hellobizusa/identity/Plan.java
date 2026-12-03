package com.hellobizusa.identity;

/** Directory plans. Paid plans unlock more photos, video and coupons (limits live in the directory module). */
public enum Plan {
    FREE, VERIFIED, FEATURED, FEATURED_PRO;
    public boolean isPaid() { return this != FREE; }
}
