package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 1 – Specification-Based Testing (Chapter 2)
 *
 * Target: PriceCalculator#calculate(basePrice, discountRate, taxRate)
 *
 * Formula:
 *   discounted = basePrice * (1 - discountRate / 100)
 *   final      = discounted * (1 + taxRate / 100)
 *
 * ── Input Dimensions and Partitions ──────────────────────────────────────────
 *
 * [D1] basePrice
 *   P1: basePrice = 0         (on-point zero boundary)
 *   P2: basePrice > 0         (typical positive value)
 *   P3: basePrice very large  (stress – floating-point precision)
 *
 * [D2] discountRate
 *   P4: discountRate = 0      (on-point – no discount applied)
 *   P5: 0 < discountRate < 100 (typical partial discount)
 *   P6: discountRate = 100    (on-point – full discount, price → 0)
 *   P7: discountRate = 1      (off-point just above lower bound)
 *   P8: discountRate = 99     (off-point just below upper bound)
 *
 * [D3] taxRate
 *   P9:  taxRate = 0          (on-point – no tax)
 *   P10: 0 < taxRate < 100    (typical partial tax)
 *   P11: taxRate = 100        (on-point – doubles discounted price)
 *   P12: taxRate = 1          (off-point just above lower bound)
 */
class PriceCalculatorSpecTest {

    private PriceCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new PriceCalculator();
    }

    // ────────────────────────────────────────────────────────────────────────
    // Parameterized standard-formula tests  [D2-P5, D3-P10]
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D1-P2 × D2-P5 × D3-P10 (typical positive base, partial discount, partial tax).
     * Verifies the core formula: discounted = base*(1 - d/100), final = discounted*(1 + t/100).
     */
    @ParameterizedTest(name = "base={0}, discount={1}%, tax={2}% → expected≈{3}")
    @CsvSource({
        "100.0,  10.0,  20.0, 108.0",    // 100*0.90*1.20 = 108
        "200.0,  25.0,  10.0, 165.0",    // 200*0.75*1.10 = 165
        "50.0,   50.0,  50.0,  37.5",    // 50*0.50*1.50  = 37.5
        "99.99,  10.0,   0.0,  89.991",  // D3-P9 mixed: only discount
        "1.0,     0.0,  18.0,  1.18"     // D2-P4 mixed: only tax
    })
    @DisplayName("Standard formula – parameterised happy paths")
    void standardFormula(double base, double discount, double tax, double expected) {
        assertThat(calculator.calculate(base, discount, tax))
                .isCloseTo(expected, within(0.001));
    }

    // ────────────────────────────────────────────────────────────────────────
    // D1-P1 On-point: basePrice = 0
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D1-P1 (on-point: basePrice = 0).
     * Any discount or tax applied to 0 must still produce 0 – invariant of multiplication by zero.
     */
    @Test
    @DisplayName("basePrice=0 → final price is always 0 regardless of rates")
    void zeroPriceAlwaysReturnsZero() {
        assertThat(calculator.calculate(0.0, 20.0, 15.0)).isEqualTo(0.0);
    }

    // ────────────────────────────────────────────────────────────────────────
    // D2-P4 On-point: discountRate = 0
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D2-P4 (on-point: discountRate = 0).
     * Zero discount must not reduce the base price; only tax is applied.
     */
    @Test
    @DisplayName("discountRate=0% → price is not reduced, only tax applies")
    void zeroDiscountOnlyTaxApplied() {
        // 100 * 1.0 * 1.20 = 120
        assertThat(calculator.calculate(100.0, 0.0, 20.0)).isCloseTo(120.0, within(0.001));
    }

    // ────────────────────────────────────────────────────────────────────────
    // D2-P6 On-point: discountRate = 100
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D2-P6 (on-point: discountRate = 100).
     * Full discount makes the discounted sub-total 0; regardless of taxRate, result must be 0.
     */
    @Test
    @DisplayName("discountRate=100% → full discount, final price = 0")
    void fullDiscountMakesPriceZero() {
        assertThat(calculator.calculate(250.0, 100.0, 18.0)).isEqualTo(0.0);
    }

    // ────────────────────────────────────────────────────────────────────────
    // D3-P9 On-point: taxRate = 0
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D3-P9 (on-point: taxRate = 0).
     * No tax: final price equals discounted price exactly.
     */
    @Test
    @DisplayName("taxRate=0% → final price equals discounted price (no tax added)")
    void zeroTaxNoTaxAdded() {
        // 100 * 0.90 * 1.0 = 90
        assertThat(calculator.calculate(100.0, 10.0, 0.0)).isCloseTo(90.0, within(0.001));
    }

    // ────────────────────────────────────────────────────────────────────────
    // D3-P11 On-point: taxRate = 100
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D3-P11 (on-point: taxRate = 100).
     * A 100% tax rate doubles the discounted price.
     */
    @Test
    @DisplayName("taxRate=100% → final price is exactly double the discounted price")
    void fullTaxDoublesPriceAfterDiscount() {
        // 100 * 0.80 * 2.0 = 160
        assertThat(calculator.calculate(100.0, 20.0, 100.0)).isCloseTo(160.0, within(0.001));
    }

    // ────────────────────────────────────────────────────────────────────────
    // D2-P7 Off-point: discountRate = 1 (just above lower bound 0)
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D2-P7 (off-point: discountRate = 1, just above 0).
     * Even a minimal 1% discount must reduce the price below the base.
     */
    @Test
    @DisplayName("discountRate=1% (off-point above 0) → price slightly reduced")
    void minimalDiscountSlightlyReducesPrice() {
        // 100 * 0.99 = 99
        double result = calculator.calculate(100.0, 1.0, 0.0);
        assertThat(result).isCloseTo(99.0, within(0.001));
        assertThat(result).isLessThan(100.0);
    }

    // ────────────────────────────────────────────────────────────────────────
    // D2-P8 Off-point: discountRate = 99 (just below upper bound 100)
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D2-P8 (off-point: discountRate = 99, just below 100).
     * A near-full discount must leave a small positive price, not zero.
     */
    @Test
    @DisplayName("discountRate=99% (off-point below 100) → price near zero but positive")
    void nearFullDiscountPriceNearZero() {
        // 100 * 0.01 = 1.0
        double result = calculator.calculate(100.0, 99.0, 0.0);
        assertThat(result).isCloseTo(1.0, within(0.001));
        assertThat(result).isGreaterThan(0.0);
    }

    // ────────────────────────────────────────────────────────────────────────
    // D3-P12 Off-point: taxRate = 1 (just above lower bound 0)
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D3-P12 (off-point: taxRate = 1, just above 0).
     * Even a 1% tax must increase the final price above the discounted price.
     */
    @Test
    @DisplayName("taxRate=1% (off-point above 0) → price slightly increased")
    void minimalTaxSlightlyIncreasesPrice() {
        // 100 * 1.0 * 1.01 = 101
        double result = calculator.calculate(100.0, 0.0, 1.0);
        assertThat(result).isCloseTo(101.0, within(0.001));
        assertThat(result).isGreaterThan(100.0);
    }

    // ────────────────────────────────────────────────────────────────────────
    // D1-P3: Large base price – floating-point precision
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Partition D1-P3 (large positive value) – stress test for floating-point correctness.
     * Ensures no overflow or precision loss for realistic high-value products.
     */
    @Test
    @DisplayName("Large base price → correct result without floating-point overflow")
    void largeBasePriceCalculatedCorrectly() {
        // 99999.99 * 0.85 * 1.20 = 101999.9898
        double expected = 99999.99 * 0.85 * 1.20;
        assertThat(calculator.calculate(99999.99, 15.0, 20.0))
                .isCloseTo(expected, within(0.01));
    }

    // ────────────────────────────────────────────────────────────────────────
    // Extreme boundary combinations: all dimensions at 0 or 100
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Boundary: all dimensions at on-points 0 or 100.
     * These four combinations form the "corners" of the valid input space.
     */
    @ParameterizedTest(name = "base={0}, discount={1}%, tax={2}% → expected={3}")
    @CsvSource({
        "0.0,     0.0,   0.0,   0.0",    // all zeros
        "0.0,   100.0, 100.0,   0.0",    // zero base, maximum rates
        "100.0,   0.0, 100.0, 200.0",    // full tax, no discount
        "100.0, 100.0,   0.0,   0.0"     // full discount, no tax
    })
    @DisplayName("Corner cases – extreme boundary combinations (0 and 100)")
    void extremeBoundaryCombinations(double base, double discount, double tax, double expected) {
        assertThat(calculator.calculate(base, discount, tax))
                .isCloseTo(expected, within(0.001));
    }

    // ────────────────────────────────────────────────────────────────────────
    // Convenience method: applyDiscountOnly
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Covers applyDiscountOnly – must equal calculate(base, discount, 0).
     * Verifies the convenience wrapper delegates correctly.
     */
    @Test
    @DisplayName("applyDiscountOnly(100, 30) → 70.0")
    void applyDiscountOnlyDelegatesCorrectly() {
        assertThat(calculator.applyDiscountOnly(100.0, 30.0)).isCloseTo(70.0, within(0.001));
    }

    // ────────────────────────────────────────────────────────────────────────
    // Convenience method: applyTaxOnly
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Covers applyTaxOnly – must equal calculate(base, 0, tax).
     * Verifies the convenience wrapper delegates correctly.
     */
    @Test
    @DisplayName("applyTaxOnly(100, 18) → 118.0")
    void applyTaxOnlyDelegatesCorrectly() {
        assertThat(calculator.applyTaxOnly(100.0, 18.0)).isCloseTo(118.0, within(0.001));
    }
}
