package com.seamline.manufacturers;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * A certification held by a manufacturer. Package-private: only the manufacturers module sees entities.
 * Created through {@link Manufacturer#addCertification}, never directly, so both sides of the
 * relationship stay in sync.
 */
@Entity
@Table(name = "certifications")
class Certification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The owning side of the relationship: this entity's table holds the manufacturer_id column.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "manufacturer_id", nullable = false)
    private Manufacturer manufacturer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CertificationType type;

    @Column(nullable = false)
    private String issuingBody;

    private String certificateNumber;

    @Column(nullable = false)
    private LocalDate issuedOn;

    @Column(nullable = false)
    private LocalDate expiresOn;

    private boolean verified;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    /** Required by JPA, which creates the object first and then fills in the fields. */
    protected Certification() {
    }

    Certification(Manufacturer manufacturer, CertificationType type, String issuingBody,
            String certificateNumber, LocalDate issuedOn, LocalDate expiresOn, boolean verified) {
        this.manufacturer = manufacturer;
        this.type = type;
        this.issuingBody = issuingBody;
        this.certificateNumber = certificateNumber;
        this.issuedOn = issuedOn;
        this.expiresOn = expiresOn;
        this.verified = verified;
    }

    Long getId() {
        return id;
    }

    Manufacturer getManufacturer() {
        return manufacturer;
    }

    CertificationType getType() {
        return type;
    }

    String getIssuingBody() {
        return issuingBody;
    }

    String getCertificateNumber() {
        return certificateNumber;
    }

    LocalDate getIssuedOn() {
        return issuedOn;
    }

    LocalDate getExpiresOn() {
        return expiresOn;
    }

    boolean isVerified() {
        return verified;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
