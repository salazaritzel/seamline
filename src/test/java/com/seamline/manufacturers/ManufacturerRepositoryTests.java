package com.seamline.manufacturers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.seamline.TestcontainersConfiguration;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

/**
 * Round-trips manufacturers through real Postgres. @DataJpaTest starts only the JPA layer
 * (entities, repositories, Flyway) and rolls back each test's transaction afterwards.
 */
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class ManufacturerRepositoryTests {

    private final ManufacturerRepository manufacturers;
    private final TestEntityManager entityManager;

    @Autowired
    ManufacturerRepositoryTests(ManufacturerRepository manufacturers, TestEntityManager entityManager) {
        this.manufacturers = manufacturers;
        this.entityManager = entityManager;
    }

    @Test
    void flywayAppliedManufacturersMigration() {
        Object applied = entityManager.getEntityManager()
                .createNativeQuery("select count(*) from flyway_schema_history where version = '2' and success")
                .getSingleResult();

        assertThat(((Number) applied).intValue()).isEqualTo(1);
    }

    @Test
    void savesAndReloadsProfileFields() {
        Long id = manufacturers.save(linenWorkshop()).getId();

        Manufacturer reloaded = reloadById(id);

        assertThat(reloaded.getName()).isEqualTo("Atelier Fiação Norte");
        assertThat(reloaded.getDescription()).isEqualTo("Small-batch linen and knitwear workshop");
        assertThat(reloaded.getWebsite()).isEqualTo("https://example.com/fiacao-norte");
        assertThat(reloaded.getCountryCode()).isEqualTo("PT");
        assertThat(reloaded.getCity()).isEqualTo("Guimarães");
        assertThat(reloaded.getNearestPort()).isEqualTo("Leixões");
        assertThat(reloaded.getMinOrderQuantity()).isEqualTo(150);
    }

    @Test
    void storesInjectionStyleTextAsPlainData() {
        // Bound parameters send values separately from the SQL, so this is stored as text, never run.
        String name = "Robert'); DROP TABLE manufacturers; --";
        Manufacturer workshop = new Manufacturer(name, null, null, "PT", "Guimarães", null, null);

        Manufacturer reloaded = reloadById(manufacturers.save(workshop).getId());

        assertThat(reloaded.getName()).isEqualTo(name);
        assertThat(manufacturers.count()).isEqualTo(1);
    }

    @Test
    void leavesLaterPhaseColumnsEmpty() {
        Manufacturer reloaded = reloadById(manufacturers.save(linenWorkshop()).getId());

        assertThat(reloaded.getOwnerAccountId()).isNull();
        assertThat(reloaded.getExternalSource()).isNull();
        assertThat(reloaded.getExternalId()).isNull();
    }

    @Test
    void setsTimestampsOnSave() {
        Manufacturer reloaded = reloadById(manufacturers.save(linenWorkshop()).getId());

        assertThat(reloaded.getCreatedAt()).isNotNull();
        assertThat(reloaded.getUpdatedAt()).isNotNull();
    }

    @Test
    void savesAndReloadsCapabilities() {
        Manufacturer workshop = linenWorkshop();
        workshop.addProductType(ProductType.SHIRTS);
        workshop.addProductType(ProductType.KNITWEAR);
        workshop.addMaterial(Material.LINEN);
        workshop.addMaterial(Material.ORGANIC_COTTON);

        Manufacturer reloaded = reloadById(manufacturers.save(workshop).getId());

        assertThat(reloaded.getProductTypes()).containsExactlyInAnyOrder(ProductType.SHIRTS, ProductType.KNITWEAR);
        assertThat(reloaded.getMaterials()).containsExactlyInAnyOrder(Material.LINEN, Material.ORGANIC_COTTON);
    }

    @Test
    void addingTheSameCapabilityTwiceKeepsOne() {
        Manufacturer workshop = linenWorkshop();
        workshop.addMaterial(Material.LINEN);
        workshop.addMaterial(Material.LINEN);

        Manufacturer reloaded = reloadById(manufacturers.save(workshop).getId());

        assertThat(reloaded.getMaterials()).containsExactly(Material.LINEN);
    }

    @Test
    void savingAManufacturerSavesItsCertifications() {
        Manufacturer workshop = linenWorkshop();
        workshop.addCertification(CertificationType.GOTS, "Control Union", "CU-123456",
                LocalDate.of(2025, 3, 1), LocalDate.of(2028, 2, 28), true);

        Manufacturer reloaded = reloadById(manufacturers.save(workshop).getId());

        assertThat(reloaded.getCertifications()).singleElement().satisfies(certification -> {
            assertThat(certification.getId()).isNotNull();
            assertThat(certification.getManufacturer().getId()).isEqualTo(reloaded.getId());
            assertThat(certification.getType()).isEqualTo(CertificationType.GOTS);
            assertThat(certification.getIssuingBody()).isEqualTo("Control Union");
            assertThat(certification.getCertificateNumber()).isEqualTo("CU-123456");
            assertThat(certification.getIssuedOn()).isEqualTo(LocalDate.of(2025, 3, 1));
            assertThat(certification.getExpiresOn()).isEqualTo(LocalDate.of(2028, 2, 28));
            assertThat(certification.isVerified()).isTrue();
            assertThat(certification.getCreatedAt()).isNotNull();
        });
    }

    @Test
    void collectionsCannotBeChangedFromOutside() {
        Manufacturer workshop = linenWorkshop();

        assertThatThrownBy(() -> workshop.getProductTypes().add(ProductType.DENIM))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> workshop.getMaterials().add(Material.WOOL))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> workshop.getCertifications().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private static Manufacturer linenWorkshop() {
        return new Manufacturer("Atelier Fiação Norte", "Small-batch linen and knitwear workshop",
                "https://example.com/fiacao-norte", "PT", "Guimarães", "Leixões", 150);
    }

    /** Writes pending changes and empties the cache, so the next read really comes from Postgres. */
    private Manufacturer reloadById(Long id) {
        entityManager.flush();
        entityManager.clear();
        return manufacturers.findById(id).orElseThrow();
    }
}
