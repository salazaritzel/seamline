package com.seamline.manufacturers;

/**
 * Where a certification stands relative to today, using a 90-day window on both sides of the expiry date.
 * Computed, never stored. See {@code CertificationValidity}.
 */
public enum CertificationStatus {
    /** Expires more than 90 days from today. */
    VALID,
    /** Expires within the next 90 days. Still valid through the expiry date itself. */
    EXPIRING_SOON,
    /** Expired within the last 90 days. */
    EXPIRED_RECENTLY,
    /** Expired more than 90 days ago. */
    EXPIRED
}
