package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Task 5 – Mocks & Stubs (Chapter 6)
 *
 * Target class: OrderProcessor
 *
 * OrderProcessor depends on two interfaces:
 *   - InventoryService (isAvailable)
 *   - PaymentGateway   (charge)
 *
 * We mock both with Mockito to test OrderProcessor in full isolation.
 *
 * Scenarios covered:
 *  1. Happy path          – inventory OK, payment OK → Order returned
 *  2. Inventory failure   – isAvailable() = false   → null, charge never called
 *  3. Payment failure     – isAvailable() = true, charge() = false → null
 *  4. Partial quantity    – first item OK, second item unavailable → null
 *  5. Empty cart          – IllegalArgumentException expected
 *  6. Null customerId     – IllegalArgumentException expected
 *  7. Multi-item happy    – all items available, correct total charged
 *  8. Order contents      – returned Order has correct customerId, items, total
 */
@ExtendWith(MockitoExtension.class)
class OrderProcessorMockTest {

    @Mock
    private InventoryService inventoryService;

    @Mock
    private PaymentGateway paymentGateway;

    @InjectMocks
    private OrderProcessor orderProcessor;

    private ShoppingCart cart;
    private Product      widget;
    private Product      gadget;

    @BeforeEach
    void setUp() {
        cart   = new ShoppingCart();
        widget = new Product("P001", "Widget", 25.0, 100);
        gadget = new Product("P002", "Gadget", 15.0,  50);
    }

    // ════════════════════════════════════════════════════════════════════════
    // Scenario 1: Happy path
    // ════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Happy path: inventory OK + payment OK → non-null Order returned")
    void process_inventoryOkAndPaymentOk_returnsOrder() {
        cart.addItem(widget, 2); // total = 50.0

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(paymentGateway.charge("customer-1", 50.0)).thenReturn(true);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNotNull();
        assertThat(order.getCustomerId()).isEqualTo("customer-1");
        assertThat(order.getTotal()).isEqualTo(50.0);
        assertThat(order.getOrderId()).isNotNull().isNotBlank();

        verify(inventoryService).isAvailable(widget, 2);
        verify(paymentGateway).charge("customer-1", 50.0);
    }

    // ════════════════════════════════════════════════════════════════════════
    // Scenario 2: Inventory failure
    // ════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Inventory failure: isAvailable=false → returns null, charge NEVER called")
    void process_inventoryUnavailable_returnsNullAndChargeNeverCalled() {
        cart.addItem(widget, 5);

        when(inventoryService.isAvailable(widget, 5)).thenReturn(false);

        Order order = orderProcessor.process("customer-2", cart);

        assertThat(order).isNull();

        // Critical assertion: payment must not be attempted when inventory fails
        verify(paymentGateway, never()).charge(anyString(), anyDouble());
    }

    // ════════════════════════════════════════════════════════════════════════
    // Scenario 3: Payment failure
    // ════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Payment failure: inventory OK but charge=false → returns null")
    void process_paymentFails_returnsNull() {
        cart.addItem(widget, 1); // total = 25.0

        when(inventoryService.isAvailable(widget, 1)).thenReturn(true);
        when(paymentGateway.charge("customer-3", 25.0)).thenReturn(false);

        Order order = orderProcessor.process("customer-3", cart);

        assertThat(order).isNull();

        // Inventory was checked and payment was attempted (but failed)
        verify(inventoryService).isAvailable(widget, 1);
        verify(paymentGateway).charge("customer-3", 25.0);
    }

    // ════════════════════════════════════════════════════════════════════════
    // Scenario 4: Partial quantity / multi-item with one unavailable
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Expected behaviour when only SOME items pass inventory:
     * The processor iterates items in order and stops at the first unavailable item.
     * Result is null and no payment is attempted.
     *
     * This tests that OrderProcessor short-circuits correctly – it does NOT
     * proceed to payment if even one item is out of stock.
     */
    @Test
    @DisplayName("Partial availability: first item OK, second unavailable → null, no charge")
    void process_partialInventory_returnsNull() {
        cart.addItem(widget, 2); // available
        cart.addItem(gadget, 10); // NOT available

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(inventoryService.isAvailable(gadget, 10)).thenReturn(false);

        Order order = orderProcessor.process("customer-4", cart);

        assertThat(order).isNull();
        verify(paymentGateway, never()).charge(anyString(), anyDouble());
    }

    // ════════════════════════════════════════════════════════════════════════
    // Scenario 5: Empty cart
    // ════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Empty cart → IllegalArgumentException, no mocks called")
    void process_emptyCart_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> orderProcessor.process("customer-5", cart))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(inventoryService, paymentGateway);
    }

    // ════════════════════════════════════════════════════════════════════════
    // Scenario 6: Null / blank customerId
    // ════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Null customerId → IllegalArgumentException before any service call")
    void process_nullCustomerId_throwsIllegalArgumentException() {
        cart.addItem(widget, 1);
        assertThatThrownBy(() -> orderProcessor.process(null, cart))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(inventoryService, paymentGateway);
    }

    @Test
    @DisplayName("Blank customerId → IllegalArgumentException")
    void process_blankCustomerId_throwsIllegalArgumentException() {
        cart.addItem(widget, 1);
        assertThatThrownBy(() -> orderProcessor.process("   ", cart))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(inventoryService, paymentGateway);
    }

    // ════════════════════════════════════════════════════════════════════════
    // Scenario 7: Multiple items – all available, correct total charged
    // ════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Multi-item happy path: correct total (sum of subtotals) is charged")
    void process_multipleItems_correctTotalCharged() {
        cart.addItem(widget, 2); // 50.0
        cart.addItem(gadget, 4); // 60.0  → total = 110.0

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(inventoryService.isAvailable(gadget, 4)).thenReturn(true);
        when(paymentGateway.charge("customer-6", 110.0)).thenReturn(true);

        Order order = orderProcessor.process("customer-6", cart);

        assertThat(order).isNotNull();
        assertThat(order.getTotal()).isEqualTo(110.0);
        verify(paymentGateway).charge("customer-6", 110.0);
    }

    // ════════════════════════════════════════════════════════════════════════
    // Scenario 8: Order contents
    // ════════════════════════════════════════════════════════════════════════

    @Test
    @DisplayName("Returned Order contains snapshot of cart items")
    void process_success_orderContainsCartSnapshot() {
        cart.addItem(widget, 3);

        when(inventoryService.isAvailable(widget, 3)).thenReturn(true);
        when(paymentGateway.charge("customer-7", 75.0)).thenReturn(true);

        Order order = orderProcessor.process("customer-7", cart);

        assertThat(order).isNotNull();
        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getItems().get(0).getProduct().getId()).isEqualTo("P001");
        assertThat(order.getItems().get(0).getQuantity()).isEqualTo(3);
    }
}
