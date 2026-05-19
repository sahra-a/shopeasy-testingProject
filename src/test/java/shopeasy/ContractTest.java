package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 3 – Design by Contract (Chapter 4)
 *
 * Tests that contracts (pre-conditions, post-conditions, invariants) implemented
 * via Java {@code assert} statements behave correctly.
 *
 * Assertions are enabled via the Maven Surefire flag {@code -ea} (already
 * configured in pom.xml), so AssertionError will be thrown on violations.
 *
 * Part A tests: contracts HOLD for valid inputs (no exception expected).
 * Part B tests: contracts are VIOLATED for invalid inputs (AssertionError expected).
 */
class ContractTest {

    private ShoppingCart  cart;
    private PriceCalculator calculator;
    private Product product;

    @BeforeEach
    void setUp() {
        cart       = new ShoppingCart();
        calculator = new PriceCalculator();
        product    = new Product("P001", "Widget", 10.0, 50);
    }

    // ════════════════════════════════════════════════════════════════════════
    // ShoppingCart.addItem — Pre-conditions
    // ════════════════════════════════════════════════════════════════════════

    // ── Part A: valid inputs – contracts hold ──────────────────────────────

    @Test
    @DisplayName("[addItem] VALID: non-null product + qty>0 → no exception")
    void addItem_validInput_noException() {
        assertThatCode(() -> cart.addItem(product, 3))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("[addItem] POST: after adding new product, itemCount increases by 1")
    void addItem_postCondition_itemCountIncreasedByOne() {
        int before = cart.itemCount();
        cart.addItem(product, 2);
        assertThat(cart.itemCount()).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("[addItem] POST: after adding existing product, itemCount stays same")
    void addItem_existingProduct_itemCountUnchanged() {
        cart.addItem(product, 1);
        int before = cart.itemCount();
        cart.addItem(product, 5);
        assertThat(cart.itemCount()).isEqualTo(before);
    }

    // ── Part B: invalid inputs – contracts violated ────────────────────────

    @Test
    @DisplayName("[addItem] PRE VIOLATION: null product → AssertionError")
    void addItem_nullProduct_violatesPreCondition() {
        assertThatThrownBy(() -> cart.addItem(null, 1))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("[addItem] PRE VIOLATION: qty=0 → AssertionError")
    void addItem_zeroQuantity_violatesPreCondition() {
        assertThatThrownBy(() -> cart.addItem(product, 0))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("[addItem] PRE VIOLATION: qty negative → AssertionError")
    void addItem_negativeQuantity_violatesPreCondition() {
        assertThatThrownBy(() -> cart.addItem(product, -5))
                .isInstanceOf(AssertionError.class);
    }

    // ════════════════════════════════════════════════════════════════════════
    // ShoppingCart.applyDiscount — Pre- & Post-conditions
    // ════════════════════════════════════════════════════════════════════════

    // ── Part A: valid inputs ───────────────────────────────────────────────

    @Test
    @DisplayName("[applyDiscount] VALID: rate=0 → returns full total, no exception")
    void applyDiscount_zeroRate_valid() {
        cart.addItem(product, 2); // total = 20.0
        assertThatCode(() -> cart.applyDiscount(0.0)).doesNotThrowAnyException();
        assertThat(cart.applyDiscount(0.0)).isCloseTo(20.0, within(0.001));
    }

    @Test
    @DisplayName("[applyDiscount] VALID: rate=50 → result <= total (post-condition)")
    void applyDiscount_fiftyPercent_resultLessThanTotal() {
        cart.addItem(product, 3); // total = 30.0
        double total      = cart.total();
        double discounted = cart.applyDiscount(50.0);
        assertThat(discounted).isLessThanOrEqualTo(total);
        assertThat(discounted).isCloseTo(15.0, within(0.001));
    }

    @Test
    @DisplayName("[applyDiscount] VALID: rate=100 → result = 0, no exception")
    void applyDiscount_fullRate_valid() {
        cart.addItem(product, 1);
        assertThatCode(() -> cart.applyDiscount(100.0)).doesNotThrowAnyException();
        assertThat(cart.applyDiscount(100.0)).isEqualTo(0.0);
    }

    // ── Part B: invalid inputs ─────────────────────────────────────────────

    @Test
    @DisplayName("[applyDiscount] PRE VIOLATION: rate=-1 → AssertionError")
    void applyDiscount_negativeRate_violatesPreCondition() {
        cart.addItem(product, 1);
        assertThatThrownBy(() -> cart.applyDiscount(-1.0))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("[applyDiscount] PRE VIOLATION: rate=101 → AssertionError")
    void applyDiscount_rateAbove100_violatesPreCondition() {
        cart.addItem(product, 1);
        assertThatThrownBy(() -> cart.applyDiscount(101.0))
                .isInstanceOf(AssertionError.class);
    }

    // ════════════════════════════════════════════════════════════════════════
    // PriceCalculator.calculate — Pre- & Post-conditions
    // ════════════════════════════════════════════════════════════════════════

    // ── Part A: valid inputs ───────────────────────────────────────────────

    @Test
    @DisplayName("[calculate] VALID: base=100, discount=10, tax=20 → no exception")
    void calculate_validInputs_noException() {
        assertThatCode(() -> calculator.calculate(100.0, 10.0, 20.0))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("[calculate] POST: result >= 0 for all valid inputs")
    void calculate_validInputs_resultNonNegative() {
        assertThat(calculator.calculate(0.0, 100.0, 100.0)).isGreaterThanOrEqualTo(0.0);
        assertThat(calculator.calculate(100.0, 0.0, 0.0)).isGreaterThanOrEqualTo(0.0);
    }

    // ── Part B: invalid inputs ─────────────────────────────────────────────

    @Test
    @DisplayName("[calculate] PRE VIOLATION: basePrice < 0 → AssertionError")
    void calculate_negativeBase_violatesPreCondition() {
        assertThatThrownBy(() -> calculator.calculate(-1.0, 10.0, 10.0))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("[calculate] PRE VIOLATION: discountRate < 0 → AssertionError")
    void calculate_negativeDiscount_violatesPreCondition() {
        assertThatThrownBy(() -> calculator.calculate(100.0, -5.0, 10.0))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("[calculate] PRE VIOLATION: discountRate > 100 → AssertionError")
    void calculate_discountAbove100_violatesPreCondition() {
        assertThatThrownBy(() -> calculator.calculate(100.0, 110.0, 10.0))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("[calculate] PRE VIOLATION: taxRate < 0 → AssertionError")
    void calculate_negativeTax_violatesPreCondition() {
        assertThatThrownBy(() -> calculator.calculate(100.0, 10.0, -1.0))
                .isInstanceOf(AssertionError.class);
    }

    @Test
    @DisplayName("[calculate] PRE VIOLATION: taxRate > 100 → AssertionError")
    void calculate_taxAbove100_violatesPreCondition() {
        assertThatThrownBy(() -> calculator.calculate(100.0, 10.0, 150.0))
                .isInstanceOf(AssertionError.class);
    }

    // ════════════════════════════════════════════════════════════════════════
    // ShoppingCart invariant: total() >= 0 after every operation
    // ════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("[invariant] total() >= 0 after addItem")
    void invariant_totalNonNegativeAfterAddItem() {
        cart.addItem(product, 5);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

    @Test
    @DisplayName("[invariant] total() >= 0 after removeItem")
    void invariant_totalNonNegativeAfterRemoveItem() {
        cart.addItem(product, 2);
        cart.removeItem("P001");
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

    @Test
    @DisplayName("[invariant] total() >= 0 after clear")
    void invariant_totalNonNegativeAfterClear() {
        cart.addItem(product, 3);
        cart.clear();
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }
}
