package com.seamline.manufacturers;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "manufacturers")
class Manufacturer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String description; 
    
    private String website;
    
    @Column(nullable = false)
    private String countryCode;
    
    @Column(nullable = false)
    private String city;

    private String nearestPort;
    
    private Integer minOrderQuantity;

    private Long ownerAccountId;
    
    private String externalSource;

    private String externalId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(
        name = "manufacturer_product_types",
        joinColumns = @JoinColumn(name = "manufacturer_id", nullable = false)
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false)
    private Set<ProductType> productTypes = new HashSet<>();

    @ElementCollection
    @CollectionTable(
        name = "manufacturer_materials",
        joinColumns = @JoinColumn(name = "manufacturer_id", nullable = false)
    )
    @Enumerated(EnumType.STRING)
    @Column(name = "material", nullable = false)
    private Set<Material> materials = new HashSet<>();

    @OneToMany(mappedBy = "manufacturer", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Certification> certifications = new ArrayList<>();

    /** Required by JPA, which creates the object first and then fills in the fields. */
    protected Manufacturer() {
    }

    Manufacturer(String name, String description, String website, String countryCode, String city, String nearestPort, Integer minOrderQuantity) {
        this.name = name;
        this.description = description;
        this.website = website;
        this.countryCode = countryCode;
        this.city = city;
        this.nearestPort = nearestPort;
        this.minOrderQuantity = minOrderQuantity;
    }

    void addProductType(ProductType productType) {
        this.productTypes.add(productType);        
    }

    void addMaterial(Material material) {
        this.materials.add(material);
    }

    /** Creates a certification that belongs to this manufacturer, adds it to the list, and returns it. */
    Certification addCertification(CertificationType type, String issuingBody, String certificateNumber, LocalDate issuedOn, LocalDate expiresOn, boolean verified) {
        
        Certification certification = new Certification(this, type, issuingBody, certificateNumber, issuedOn, expiresOn, verified);         
        this.certifications.add(certification);
        return certification;
    }

    Long getId() {
       return id;
    }

    String getName() {
        return name;
    }

    String getDescription() {
        return description;
    }

    String getWebsite() {
        return website;
    }

    String getCountryCode() {
       return countryCode;
    }

    String getCity() {
        return city;
    }

    String getNearestPort() {
        return nearestPort;
    }

    Integer getMinOrderQuantity() {
        return minOrderQuantity;
    }

    Long getOwnerAccountId() {
        return ownerAccountId;
    }

    String getExternalSource() {
        return externalSource;
    }

    String getExternalId() {
        return externalId;
    }

    Set<ProductType> getProductTypes() {
        return Collections.unmodifiableSet(productTypes);
    }

    Set<Material> getMaterials() {
        return Collections.unmodifiableSet(materials);
    }

    List<Certification> getCertifications() {
        return Collections.unmodifiableList(certifications);
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
