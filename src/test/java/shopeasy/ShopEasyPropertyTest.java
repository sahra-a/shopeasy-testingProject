package shopeasy;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

import static org.assertj.core.api.Assertions.*;


class ShopEasyPropertyTest {


    @Property
    void finalPriceIsNeverNegative(
            @ForAll @DoubleRange(min = 0, max = 100_000) double base,
            @ForAll @DoubleRange(min = 0, max = 100)     double discount,
            @ForAll @DoubleRange(min = 0, max = 100)     double tax) {

        PriceCalculator calc = new PriceCalculator();
        double result = calc.calculate(base, discount, tax);
        assertThat(result).isGreaterThanOrEqualTo(0.0);
    }


    @Property
    void zeroDiscountAndZeroTaxReturnsBasePrice(
            @ForAll @DoubleRange(min = 0, max = 100_000) double base) {

        PriceCalculator calc = new PriceCalculator();
        double result = calc.calculate(base, 0.0, 0.0);
        assertThat(result).isCloseTo(base, within(0.0001));
    }


    @Property
    void higherDiscountNeverIncreasesPrice(
            @ForAll @DoubleRange(min = 0.01, max = 10_000) double base,
            @ForAll @DoubleRange(min = 0,    max = 99)     double lowerDiscount,
            @ForAll @DoubleRange(min = 0,    max = 100)    double tax) {

        // Ensure higherDiscount > lowerDiscount while staying in [0,100]
        double higherDiscount = Math.min(lowerDiscount + 1.0, 100.0);

        PriceCalculator calc = new PriceCalculator();
        double priceLower  = calc.calculate(base, lowerDiscount,  tax);
        double priceHigher = calc.calculate(base, higherDiscount, tax);

        assertThat(priceHigher)
                .as("Higher discount should yield price <= lower discount price")
                .isLessThanOrEqualTo(priceLower + 1e-9); // small tolerance for FP
    }


    @Property
    void higherTaxNeverDecreasesPrice(
            @ForAll @DoubleRange(min = 0.01, max = 10_000) double base,
            @ForAll @DoubleRange(min = 0,    max = 100)    double discount,
            @ForAll @DoubleRange(min = 0,    max = 99)     double lowerTax) {

        double higherTax = Math.min(lowerTax + 1.0, 100.0);

        PriceCalculator calc = new PriceCalculator();
        double priceLowerTax  = calc.calculate(base, discount, lowerTax);
        double priceHigherTax = calc.calculate(base, discount, higherTax);

        assertThat(priceHigherTax)
                .as("Higher tax should yield price >= lower tax price")
                .isGreaterThanOrEqualTo(priceLowerTax - 1e-9);
    }


    @Property
    void cartTotalIsCommutative(
            @ForAll("validProducts") Product productA,
            @ForAll("validProducts") Product productB,
            @ForAll @IntRange(min = 1, max = 20) int qtyA,
            @ForAll @IntRange(min = 1, max = 20) int qtyB) {

        // Ensure the two products are distinct (different ids)
        // If jqwik generates the same id, skip by assuming they're the same product
        if (productA.getId().equals(productB.getId())) return;

        ShoppingCart cartAB = new ShoppingCart();
        cartAB.addItem(productA, qtyA);
        cartAB.addItem(productB, qtyB);

        ShoppingCart cartBA = new ShoppingCart();
        cartBA.addItem(productB, qtyB);
        cartBA.addItem(productA, qtyA);

        assertThat(cartAB.total())
                .as("Cart total must be order-independent (commutative)")
                .isCloseTo(cartBA.total(), within(0.0001));
    }

    // ════════════════════════════════════════════════════════════════════════
    // Custom provider: generates valid Product instances
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Generates arbitrary valid Product objects.
     * Used by the cartTotalIsCommutative property to provide realistic test data.
     */
    @Provide
    Arbitrary<Product> validProducts() {
        Arbitrary<String> ids    = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(4)
                                             .map(s -> "P-" + s.toUpperCase());
        Arbitrary<String> names  = Arbitraries.strings().alpha().ofMinLength(2).ofMaxLength(10);
        Arbitrary<Double> prices = Arbitraries.doubles().between(0.01, 999.99);

        return Combinators.combine(ids, names, prices)
                .as((id, name, price) -> new Product(id, name, price, 100));
    }
}
