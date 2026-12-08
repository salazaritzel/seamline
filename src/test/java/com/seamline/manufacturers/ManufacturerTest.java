package com.seamline.manufacturers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests for the invariants Manufacturer guards in its constructor and add methods.
 * Plain JUnit: no Spring and no database, so they run in milliseconds.
 *
 * Each test starts from valid values and changes one argument, so a failure points at one rule.
 * Invalid input throws IllegalArgumentException whose message names the field.
 */
class ManufacturerTest {

    private static final String NAME = "Atelier Fiação Norte";
    private static final String DESCRIPTION = "Small-batch linen and knitwear workshop";
    private static final String WEBSITE = "https://example.com/fiacao-norte";
    private static final String COUNTRY_CODE = "PT";
    private static final String CITY = "Guimarães";
    private static final String NEAREST_PORT = "Leixões";
    private static final Integer MIN_ORDER_QUANTITY = 150;

    @Test
    void createsAManufacturerFromValidValues() {
        Manufacturer manufacturer = new Manufacturer(NAME, DESCRIPTION, WEBSITE, COUNTRY_CODE, CITY,
                NEAREST_PORT, MIN_ORDER_QUANTITY);

        assertThat(manufacturer.getName()).isEqualTo(NAME);
        assertThat(manufacturer.getDescription()).isEqualTo(DESCRIPTION);
        assertThat(manufacturer.getWebsite()).isEqualTo(WEBSITE);
        assertThat(manufacturer.getCountryCode()).isEqualTo(COUNTRY_CODE);
        assertThat(manufacturer.getCity()).isEqualTo(CITY);
        assertThat(manufacturer.getNearestPort()).isEqualTo(NEAREST_PORT);
        assertThat(manufacturer.getMinOrderQuantity()).isEqualTo(MIN_ORDER_QUANTITY);
    }

    @Test
    void optionalFieldsMayBeLeftOut() {
        Manufacturer manufacturer = new Manufacturer(NAME, null, null, COUNTRY_CODE, CITY, null, null);

        assertThat(manufacturer.getDescription()).isNull();
        assertThat(manufacturer.getWebsite()).isNull();
        assertThat(manufacturer.getNearestPort()).isNull();
        assertThat(manufacturer.getMinOrderQuantity()).isNull();
    }

    @Test
    void errorMessageNamesTheFieldButDoesNotEchoTheRejectedValue() {
        // Echoing raw input into messages can leak data or inject into logs and HTML.
        assertThatIllegalArgumentException()
                .isThrownBy(() -> withName("Secret\u0000Value"))
                .withMessageContaining("name")
                .withMessageNotContaining("Secret");
    }

    @Nested
    class Name {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   ", "\t"})
        void isRequired(String name) {
            assertThatIllegalArgumentException().isThrownBy(() -> withName(name)).withMessageContaining("name");
        }

        @Test
        void isTrimmed() {
            assertThat(withName("  Atelier Norte  ").getName()).isEqualTo("Atelier Norte");
        }

        @Test
        void keepsQuotesAndSymbolsAsTyped() {
            // Parameterized queries make these harmless, so there is nothing to strip.
            String name = "O'Neill & Sons; \"Knit\" <Co>";

            assertThat(withName(name).getName()).isEqualTo(name);
        }

        @Test
        void acceptsUpTo200Characters() {
            assertThatNoException().isThrownBy(() -> withName("a".repeat(200)));
        }

        @Test
        void rejectsMoreThan200Characters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withName("a".repeat(201)))
                    .withMessageContaining("name");
        }

        @ParameterizedTest
        @ValueSource(strings = {"Atelier\u0000Norte", "Atelier\nNorte", "Atelier\rNorte", "Atelier\u001BNorte"})
        void rejectsControlCharacters(String name) {
            assertThatIllegalArgumentException().isThrownBy(() -> withName(name)).withMessageContaining("name");
        }
    }

    @Nested
    class Description {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void isOptionalAndBlankBecomesNull(String description) {
            assertThat(withDescription(description).getDescription()).isNull();
        }

        @Test
        void isTrimmed() {
            assertThat(withDescription("  Linen specialists  ").getDescription()).isEqualTo("Linen specialists");
        }

        @Test
        void allowsLineBreaksAndTabs() {
            // Unlike one-line fields, a description is free text that may span lines.
            String description = "Linen specialists.\r\nSmall batches:\tfrom 150 units.";

            assertThat(withDescription(description).getDescription()).isEqualTo(description);
        }

        @ParameterizedTest
        @ValueSource(strings = {"Linen\u0000workshop", "Linen\u001B[31mworkshop", "Linen\u0007workshop"})
        void rejectsOtherControlCharacters(String description) {
            assertThatIllegalArgumentException().isThrownBy(() -> withDescription(description))
                    .withMessageContaining("description");
        }

        @Test
        void acceptsUpTo2000Characters() {
            assertThatNoException().isThrownBy(() -> withDescription("a".repeat(2000)));
        }

        @Test
        void rejectsMoreThan2000Characters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withDescription("a".repeat(2001)))
                    .withMessageContaining("description");
        }
    }

    @Nested
    class Website {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void isOptionalAndBlankBecomesNull(String website) {
            assertThat(withWebsite(website).getWebsite()).isNull();
        }

        @ParameterizedTest
        @ValueSource(strings = {"https://example.com", "http://example.com/about", "HTTPS://EXAMPLE.COM/a?b=c"})
        void acceptsHttpAndHttpsUrls(String website) {
            assertThat(withWebsite(website).getWebsite()).isEqualTo(website);
        }

        @Test
        void isTrimmed() {
            assertThat(withWebsite("  https://example.com  ").getWebsite()).isEqualTo("https://example.com");
        }

        @ParameterizedTest
        @ValueSource(strings = {
                "javascript:alert(1)",                        // runs script when rendered as a link (XSS)
                "JavaScript:alert(1)",                        // schemes are case-insensitive
                "data:text/html,<script>alert(1)</script>",   // inline HTML document
                "ftp://example.com",                          // not a web page
                "file:///etc/passwd",                         // local file
                "example.com",                                // no scheme
                "//example.com",                              // scheme-relative
                "https://",                                   // no host
                "http://exa mple.com"                         // not a valid URL
        })
        void rejectsAnythingButAnAbsoluteHttpOrHttpsUrl(String website) {
            assertThatIllegalArgumentException().isThrownBy(() -> withWebsite(website))
                    .withMessageContaining("website");
        }

        @Test
        void acceptsUpTo2048Characters() {
            String website = "https://example.com/" + "a".repeat(2048 - 20);

            assertThatNoException().isThrownBy(() -> withWebsite(website));
        }

        @Test
        void rejectsMoreThan2048Characters() {
            String website = "https://example.com/" + "a".repeat(2049 - 20);

            assertThatIllegalArgumentException().isThrownBy(() -> withWebsite(website))
                    .withMessageContaining("website");
        }
    }

    @Nested
    class CountryCode {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void isRequired(String countryCode) {
            assertThatIllegalArgumentException().isThrownBy(() -> withCountryCode(countryCode))
                    .withMessageContaining("countryCode");
        }

        @ParameterizedTest
        @ValueSource(strings = {"pt", " PT ", "Pt"})
        void isTrimmedAndUppercased(String countryCode) {
            assertThat(withCountryCode(countryCode).getCountryCode()).isEqualTo("PT");
        }

        @ParameterizedTest
        @ValueSource(strings = {"PRT", "P", "P1", "12", "P T"})
        void rejectsAnythingButTwoLetters(String countryCode) {
            assertThatIllegalArgumentException().isThrownBy(() -> withCountryCode(countryCode))
                    .withMessageContaining("countryCode");
        }

        @ParameterizedTest
        @ValueSource(strings = {"ZZ", "QQ", "UK"}) // the UK's ISO 3166-1 code is GB
        void rejectsCodesThatAreNotIsoCountries(String countryCode) {
            assertThatIllegalArgumentException().isThrownBy(() -> withCountryCode(countryCode))
                    .withMessageContaining("countryCode");
        }
    }

    @Nested
    class City {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void isRequired(String city) {
            assertThatIllegalArgumentException().isThrownBy(() -> withCity(city)).withMessageContaining("city");
        }

        @Test
        void isTrimmed() {
            assertThat(withCity("  Porto  ").getCity()).isEqualTo("Porto");
        }

        @ParameterizedTest
        @ValueSource(strings = {"L'Aquila", "São Paulo", "Hồ Chí Minh City", "Saint-Étienne"})
        void acceptsRealCityNamesAsTyped(String city) {
            assertThat(withCity(city).getCity()).isEqualTo(city);
        }

        @Test
        void rejectsMoreThan100Characters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withCity("a".repeat(101)))
                    .withMessageContaining("city");
        }

        @Test
        void rejectsControlCharacters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withCity("Porto\nLisbon"))
                    .withMessageContaining("city");
        }
    }

    @Nested
    class NearestPort {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void isOptionalAndBlankBecomesNull(String nearestPort) {
            assertThat(withNearestPort(nearestPort).getNearestPort()).isNull();
        }

        @Test
        void isTrimmed() {
            assertThat(withNearestPort("  Leixões  ").getNearestPort()).isEqualTo("Leixões");
        }

        @Test
        void rejectsMoreThan100Characters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withNearestPort("a".repeat(101)))
                    .withMessageContaining("nearestPort");
        }

        @Test
        void rejectsControlCharacters() {
            assertThatIllegalArgumentException().isThrownBy(() -> withNearestPort("Leixões\u0000"))
                    .withMessageContaining("nearestPort");
        }
    }

    @Nested
    class MinOrderQuantity {

        @ParameterizedTest
        @NullSource
        @ValueSource(ints = {1, 150, 1_000_000})
        void isOptionalAndMustBePositive(Integer minOrderQuantity) {
            assertThat(withMinOrderQuantity(minOrderQuantity).getMinOrderQuantity()).isEqualTo(minOrderQuantity);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        void rejectsZeroAndNegativeValues(int minOrderQuantity) {
            assertThatIllegalArgumentException().isThrownBy(() -> withMinOrderQuantity(minOrderQuantity))
                    .withMessageContaining("minOrderQuantity");
        }
    }

    @Nested
    class Capabilities {

        @Test
        void rejectsAMissingProductType() {
            Manufacturer manufacturer = valid();

            assertThatIllegalArgumentException().isThrownBy(() -> manufacturer.addProductType(null))
                    .withMessageContaining("productType");
            assertThat(manufacturer.getProductTypes()).isEmpty();
        }

        @Test
        void rejectsAMissingMaterial() {
            Manufacturer manufacturer = valid();

            assertThatIllegalArgumentException().isThrownBy(() -> manufacturer.addMaterial(null))
                    .withMessageContaining("material");
            assertThat(manufacturer.getMaterials()).isEmpty();
        }
    }

    // One helper per field: valid values everywhere except the argument under test.

    private static Manufacturer valid() {
        return new Manufacturer(NAME, DESCRIPTION, WEBSITE, COUNTRY_CODE, CITY, NEAREST_PORT, MIN_ORDER_QUANTITY);
    }

    private static Manufacturer withName(String name) {
        return new Manufacturer(name, DESCRIPTION, WEBSITE, COUNTRY_CODE, CITY, NEAREST_PORT, MIN_ORDER_QUANTITY);
    }

    private static Manufacturer withDescription(String description) {
        return new Manufacturer(NAME, description, WEBSITE, COUNTRY_CODE, CITY, NEAREST_PORT, MIN_ORDER_QUANTITY);
    }

    private static Manufacturer withWebsite(String website) {
        return new Manufacturer(NAME, DESCRIPTION, website, COUNTRY_CODE, CITY, NEAREST_PORT, MIN_ORDER_QUANTITY);
    }

    private static Manufacturer withCountryCode(String countryCode) {
        return new Manufacturer(NAME, DESCRIPTION, WEBSITE, countryCode, CITY, NEAREST_PORT, MIN_ORDER_QUANTITY);
    }

    private static Manufacturer withCity(String city) {
        return new Manufacturer(NAME, DESCRIPTION, WEBSITE, COUNTRY_CODE, city, NEAREST_PORT, MIN_ORDER_QUANTITY);
    }

    private static Manufacturer withNearestPort(String nearestPort) {
        return new Manufacturer(NAME, DESCRIPTION, WEBSITE, COUNTRY_CODE, CITY, nearestPort, MIN_ORDER_QUANTITY);
    }

    private static Manufacturer withMinOrderQuantity(Integer minOrderQuantity) {
        return new Manufacturer(NAME, DESCRIPTION, WEBSITE, COUNTRY_CODE, CITY, NEAREST_PORT, minOrderQuantity);
    }
}
