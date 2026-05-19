package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 2 – Structural Testing & Code Coverage (Chapter 3)
 *
 * Target class: ShoppingCart
 *
 * Workflow:
 *  1. Write specification-based tests first.
 *  2. Run "mvn test" → JaCoCo generates target/site/jacoco/index.html
 *  3. Identify uncovered branches and add targeted tests.
 *  4. Goal: >= 80% branch coverage on ShoppingCart.
 *
 * Branch map for ShoppingCart:
 *  addItem        – product already in cart (T/F)
 *  removeItem     – product found (T/F), cart empty (T/F)
 *  updateQuantity – quantity <= 0 (T/F), product found (T/F)
 *  applyDiscount  – discountRate = 0 vs > 0
 *  total          – empty cart vs non-empty
 */
class ShoppingCartStructuralTest {

    private ShoppingCart cart;
    private Product apple;
    private Product banana;
    private Product cherry;

    @BeforeEach
    void setUp() {
        cart   = new ShoppingCart();
        apple  = new Product("P001", "Apple",  1.50, 100);
        banana = new Product("P002", "Banana", 0.80,  50);
        cherry = new Product("P003", "Cherry", 2.00,  30);
    }

    // ── addItem: new product (product NOT in cart branch) ────────────────────

    @Test
    @DisplayName("addItem: new product added → itemCount increases to 1")
    void addItem_newProduct_itemCountIncreases() {
        cart.addItem(apple, 3);
        assertThat(cart.itemCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("addItem: new product added → total equals unitPrice × qty")
    void addItem_newProduct_totalCorrect() {
        cart.addItem(apple, 4);
        assertThat(cart.total()).isCloseTo(6.0, within(0.001)); // 4 * 1.50
    }

    // ── addItem: existing product (product ALREADY in cart branch) ───────────

    @Test
    @DisplayName("addItem: same product added twice → quantities combined, itemCount stays 1")
    void addItem_existingProduct_quantitiesMerged() {
        cart.addItem(apple, 2);
        cart.addItem(apple, 3);
        assertThat(cart.itemCount()).isEqualTo(1);
        assertThat(cart.total()).isCloseTo(7.5, within(0.001)); // 5 * 1.50
    }

    @Test
    @DisplayName("addItem: two different products → itemCount = 2")
    void addItem_twoDifferentProducts_itemCountTwo() {
        cart.addItem(apple, 1);
        cart.addItem(banana, 2);
        assertThat(cart.itemCount()).isEqualTo(2);
    }

    // ── removeItem: product found in cart ────────────────────────────────────

    @Test
    @DisplayName("removeItem: existing product → removed, itemCount decreases")
    void removeItem_existingProduct_removed() {
        cart.addItem(apple, 2);
        cart.addItem(banana, 1);
        cart.removeItem("P001");
        assertThat(cart.itemCount()).isEqualTo(1);
        assertThat(cart.total()).isCloseTo(0.80, within(0.001));
    }

    // ── removeItem: product NOT in cart (no-op branch) ───────────────────────

    @Test
    @DisplayName("removeItem: product not in cart → no-op, itemCount unchanged")
    void removeItem_nonExistentProduct_noOp() {
        cart.addItem(apple, 2);
        cart.removeItem("UNKNOWN");
        assertThat(cart.itemCount()).isEqualTo(1);
    }

    // ── removeItem: empty cart ────────────────────────────────────────────────

    @Test
    @DisplayName("removeItem: empty cart → no exception, itemCount still 0")
    void removeItem_emptyCart_noException() {
        assertThatCode(() -> cart.removeItem("P001")).doesNotThrowAnyException();
        assertThat(cart.itemCount()).isEqualTo(0);
    }

    // ── updateQuantity: valid product, valid qty ──────────────────────────────

    @Test
    @DisplayName("updateQuantity: valid product + qty → quantity and total updated")
    void updateQuantity_validProductAndQty_updated() {
        cart.addItem(apple, 1);
        cart.updateQuantity("P001", 5);
        assertThat(cart.total()).isCloseTo(7.5, within(0.001)); // 5 * 1.50
    }

    // ── updateQuantity: quantity <= 0 (invalid qty branch) ───────────────────

    @Test
    @DisplayName("updateQuantity: qty = 0 → IllegalArgumentException")
    void updateQuantity_zeroQty_throws() {
        cart.addItem(apple, 1);
        assertThatThrownBy(() -> cart.updateQuantity("P001", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("updateQuantity: qty negative → IllegalArgumentException")
    void updateQuantity_negativeQty_throws() {
        cart.addItem(apple, 1);
        assertThatThrownBy(() -> cart.updateQuantity("P001", -3))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── updateQuantity: product NOT in cart ──────────────────────────────────

    @Test
    @DisplayName("updateQuantity: product not in cart → IllegalArgumentException")
    void updateQuantity_productNotInCart_throws() {
        assertThatThrownBy(() -> cart.updateQuantity("UNKNOWN", 2))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── applyDiscount: zero discount (branch: rate = 0) ─────────────────────

    @Test
    @DisplayName("applyDiscount: rate=0 → returns same total, no reduction")
    void applyDiscount_zeroRate_returnsTotalUnchanged() {
        cart.addItem(apple, 2); // total = 3.0
        double discounted = cart.applyDiscount(0.0);
        assertThat(discounted).isCloseTo(3.0, within(0.001));
    }

    // ── applyDiscount: positive discount ─────────────────────────────────────

    @Test
    @DisplayName("applyDiscount: rate=10% → returns 90% of total")
    void applyDiscount_tenPercent_returnsReducedTotal() {
        cart.addItem(apple, 4); // total = 6.0
        double discounted = cart.applyDiscount(10.0);
        assertThat(discounted).isCloseTo(5.4, within(0.001)); // 6.0 * 0.90
    }

    @Test
    @DisplayName("applyDiscount: rate=100% → returns 0")
    void applyDiscount_fullRate_returnsZero() {
        cart.addItem(banana, 5); // total = 4.0
        double discounted = cart.applyDiscount(100.0);
        assertThat(discounted).isEqualTo(0.0);
    }

    // ── total: empty cart ─────────────────────────────────────────────────────

    @Test
    @DisplayName("total: empty cart → 0.0")
    void total_emptyCart_returnsZero() {
        assertThat(cart.total()).isEqualTo(0.0);
    }

    // ── total: multiple products ──────────────────────────────────────────────

    @Test
    @DisplayName("total: multiple products → sum of all subtotals")
    void total_multipleProducts_sumsCorrectly() {
        cart.addItem(apple, 2);   // 3.00
        cart.addItem(banana, 5);  // 4.00
        cart.addItem(cherry, 1);  // 2.00
        assertThat(cart.total()).isCloseTo(9.0, within(0.001));
    }

    // ── clear ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("clear: removes all items → itemCount=0, total=0")
    void clear_removesAllItems() {
        cart.addItem(apple, 3);
        cart.addItem(banana, 2);
        cart.clear();
        assertThat(cart.itemCount()).isEqualTo(0);
        assertThat(cart.total()).isEqualTo(0.0);
    }

    // ── getItems: unmodifiable view ───────────────────────────────────────────

    @Test
    @DisplayName("getItems: returned list is unmodifiable")
    void getItems_returnsUnmodifiableList() {
        cart.addItem(apple, 1);
        assertThatThrownBy(() -> cart.getItems().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    // ── invariant: total is always >= 0 ──────────────────────────────────────

    @Test
    @DisplayName("Invariant: total is always >= 0 after various operations")
    void invariant_totalNeverNegative() {
        cart.addItem(apple, 10);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
        cart.applyDiscount(50.0);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
        cart.removeItem("P001");
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }
}
