package com.seamline.manufacturers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.time.LocalDate;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests for the invariants a Certification guards. Certifications are only created through
 * Manufacturer.addCertification, so every test goes through that method, the same path the app uses.
 */
class CertificationTest {

    private static final CertificationType TYPE = CertificationType.GOTS;
    private static final String ISSUING_BODY = "Control Union";
    private static final String CERTIFICATE_NUMBER = "CU-123456";
    private static final LocalDate ISSUED_ON = LocalDate.of(2025, 3, 1);
    private static final LocalDate EXPIRES_ON = LocalDate.of(2028, 2, 28);

    private final Manufacturer manufacturer =
            new Manufacturer("Atelier Fiação Norte", null, null, "PT", "Guimarães", null, null);

    @Test
    void addsAValidCertificationToItsManufacturer() {
        Certification certification = manufacturer.addCertification(TYPE, ISSUING_BODY, CERTIFICATE_NUMBER,
                ISSUED_ON, EXPIRES_ON, true);

        assertThat(manufacturer.getCertifications()).containsExactly(certification);
        assertThat(certification.getManufacturer()).isSameAs(manufacturer);
        assertThat(certification.getType()).isEqualTo(TYPE);
        assertThat(certification.getIssuingBody()).isEqualTo(ISSUING_BODY);
        assertThat(certification.getCertificateNumber()).isEqualTo(CERTIFICATE_NUMBER);
        assertThat(certification.getIssuedOn()).isEqualTo(ISSUED_ON);
        assertThat(certification.getExpiresOn()).isEqualTo(EXPIRES_ON);
        assertThat(certification.isVerified()).isTrue();
    }

    @Test
    void anInvalidCertificationIsNotAddedToTheList() {
        assertThatIllegalArgumentException().isThrownBy(() -> manufacturer.addCertification(TYPE, ISSUING_BODY,
                CERTIFICATE_NUMBER, ISSUED_ON, ISSUED_ON.minusDays(1), true));

        assertThat(manufacturer.getCertifications()).isEmpty();
    }

    @Test
    void typeIsRequired() {
        assertThatIllegalArgumentException().isThrownBy(() -> manufacturer.addCertification(null, ISSUING_BODY,
                CERTIFICATE_NUMBER, ISSUED_ON, EXPIRES_ON, true)).withMessageContaining("type");
    }

    @Nested
    class IssuingBody {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void isRequired(String issuingBody) {
            assertThatIllegalArgumentException().isThrownBy(() -> withIssuingBody(issuingBody))
                    .withMessageContaining("issuingBody");
        }

        @Test
        void isTrimmed() {
            assertThat(withIssuingBody("  Control Union  ").getIssuingBody()).isEqualTo("Control Union");
        }

        @Test
        void acceptsUpTo200Characters() {
            assertThatNoException().isThrownBy(() -> withIssuingBody("a".repeat(200)));
        }

        @Test
        void rejectsMoreThan200Characters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withIssuingBody("a".repeat(201)))
                    .withMessageContaining("issuingBody");
        }

        @Test
        void rejectsControlCharacters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withIssuingBody("Control\u0000Union"))
                    .withMessageContaining("issuingBody");
        }
    }

    @Nested
    class CertificateNumber {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void isOptionalAndBlankBecomesNull(String certificateNumber) {
            assertThat(withCertificateNumber(certificateNumber).getCertificateNumber()).isNull();
        }

        @Test
        void isTrimmed() {
            assertThat(withCertificateNumber("  CU-123456  ").getCertificateNumber()).isEqualTo("CU-123456");
        }

        @Test
        void rejectsMoreThan100Characters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withCertificateNumber("a".repeat(101)))
                    .withMessageContaining("certificateNumber");
        }

        @Test
        void rejectsControlCharacters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withCertificateNumber("CU-123\n456"))
                    .withMessageContaining("certificateNumber");
        }
    }

    @Nested
    class ValidityDates {

        @Test
        void issuedOnIsRequired() {
            assertThatIllegalArgumentException().isThrownBy(() -> withDates(null, EXPIRES_ON))
                    .withMessageContaining("issuedOn");
        }

        @Test
        void expiresOnIsRequired() {
            assertThatIllegalArgumentException().isThrownBy(() -> withDates(ISSUED_ON, null))
                    .withMessageContaining("expiresOn");
        }

        @Test
        void acceptsExpiryOneDayAfterIssue() {
            assertThatNoException().isThrownBy(() -> withDates(ISSUED_ON, ISSUED_ON.plusDays(1)));
        }

        @Test
        void rejectsExpiryOnTheIssueDate() {
            assertThatIllegalArgumentException().isThrownBy(() -> withDates(ISSUED_ON, ISSUED_ON))
                    .withMessageContaining("expiresOn");
        }

        @Test
        void rejectsExpiryBeforeTheIssueDate() {
            assertThatIllegalArgumentException().isThrownBy(() -> withDates(ISSUED_ON, ISSUED_ON.minusYears(1)))
                    .withMessageContaining("expiresOn");
        }
    }

    // Valid values everywhere except the argument under test.

    private Certification withIssuingBody(String issuingBody) {
        return manufacturer.addCertification(TYPE, issuingBody, CERTIFICATE_NUMBER, ISSUED_ON, EXPIRES_ON, true);
    }

    private Certification withCertificateNumber(String certificateNumber) {
        return manufacturer.addCertification(TYPE, ISSUING_BODY, certificateNumber, ISSUED_ON, EXPIRES_ON, true);
    }

    private Certification withDates(LocalDate issuedOn, LocalDate expiresOn) {
        return manufacturer.addCertification(TYPE, ISSUING_BODY, CERTIFICATE_NUMBER, issuedOn, expiresOn, true);
    }
}
