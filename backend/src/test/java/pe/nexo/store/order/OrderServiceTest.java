package pe.nexo.store.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.nexo.store.order.dto.CreateOrderRequest;
import pe.nexo.store.order.dto.OrderItemRequest;
import pe.nexo.store.order.dto.OrderResponse;
import pe.nexo.store.product.Product;
import pe.nexo.store.product.ProductNotFoundException;
import pe.nexo.store.product.ProductService;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

  @Mock private OrderRepository orders;
  @Mock private ProductService products;

  private OrderService service;

  @BeforeEach
  void setUp() {
    service = new OrderService(orders, products);
  }

  @Test
  void createsOrderReservingStockAndCalculatingTotal() {
    Product monitor = product(1L, "Monitor", "500.00", 10);
    Product mouse = product(2L, "Mouse", "49.90", 5);
    when(products.findForOrder(1L)).thenReturn(monitor);
    when(products.findForOrder(2L)).thenReturn(mouse);
    returnSavedOrder();

    OrderResponse response = service.create(request(null, line(1L, 2), line(2L, 3)));

    assertThat(monitor.getStock()).isEqualTo(8);
    assertThat(mouse.getStock()).isEqualTo(2);
    assertThat(response.total()).isEqualByComparingTo("1149.70");
    assertThat(response.status()).isEqualTo("CREATED");
    assertThat(response.orderNumber()).startsWith("NX-");
    assertThat(response.items())
        .extracting(OrderResponse.OrderLineResponse::lineTotal)
        .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
        .containsExactly(new BigDecimal("1000.00"), new BigDecimal("149.70"));
  }

  @Test
  void mergesRepeatedProductLinesIntoOneItem() {
    Product monitor = product(1L, "Monitor", "500.00", 10);
    when(products.findForOrder(1L)).thenReturn(monitor);
    returnSavedOrder();

    OrderResponse response = service.create(request(null, line(1L, 1), line(1L, 2)));

    assertThat(response.items()).hasSize(1);
    assertThat(response.items().get(0).quantity()).isEqualTo(3);
    assertThat(monitor.getStock()).isEqualTo(7);
  }

  @Test
  void appliesTenPercentDiscountWithCouponIgnoringCase() {
    when(products.findForOrder(1L)).thenReturn(product(1L, "Teclado", "199.99", 10));
    returnSavedOrder();

    OrderResponse response = service.create(request("nexo10", line(1L, 1)));

    assertThat(response.total()).isEqualByComparingTo("179.99");
  }

  @Test
  void ignoresUnknownCoupon() {
    when(products.findForOrder(1L)).thenReturn(product(1L, "Teclado", "199.99", 10));
    returnSavedOrder();

    OrderResponse response = service.create(request("FALSO50", line(1L, 1)));

    assertThat(response.total()).isEqualByComparingTo("199.99");
  }

  @Test
  void rejectsOrderWhenStockIsInsufficient() {
    Product monitor = product(1L, "Monitor", "500.00", 1);
    when(products.findForOrder(1L)).thenReturn(monitor);

    assertThatThrownBy(() -> service.create(request(null, line(1L, 2))))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("stock suficiente");
    assertThat(monitor.getStock()).isEqualTo(1);
    verify(orders, never()).save(any());
  }

  @Test
  void rejectsOrderWithUnknownProduct() {
    when(products.findForOrder(99L)).thenThrow(new ProductNotFoundException(99L));

    assertThatThrownBy(() -> service.create(request(null, line(99L, 1))))
        .isInstanceOf(ProductNotFoundException.class);
    verify(orders, never()).save(any());
  }

  @Test
  void normalizesCustomerData() {
    when(products.findForOrder(1L)).thenReturn(product(1L, "Mouse", "49.90", 5));
    when(orders.save(any(CustomerOrder.class)))
        .thenAnswer(invocation -> {
          CustomerOrder order = invocation.getArgument(0);
          assertThat(order.getEmail()).isEqualTo("ana@correo.pe");
          assertThat(order.getCustomerName()).isEqualTo("Ana Pérez");
          return order;
        });

    service.create(
        new CreateOrderRequest(
            "  Ana Pérez ",
            " Ana@Correo.PE ",
            "999888777",
            "Av. Siempre Viva 123",
            "Lima",
            "YAPE",
            null,
            List.of(line(1L, 1))));

    verify(orders).save(any(CustomerOrder.class));
  }

  private void returnSavedOrder() {
    when(orders.save(any(CustomerOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
  }

  private static CreateOrderRequest request(String coupon, OrderItemRequest... lines) {
    return new CreateOrderRequest(
        "Ana Pérez",
        "ana@correo.pe",
        "999888777",
        "Av. Siempre Viva 123",
        "Lima",
        "YAPE",
        coupon,
        List.of(lines));
  }

  private static OrderItemRequest line(Long productId, int quantity) {
    return new OrderItemRequest(productId, quantity);
  }

  private static Product product(Long id, String name, String price, int stock) {
    return new Product(
        id,
        "SKU-" + id,
        name,
        "Setup",
        new BigDecimal(price),
        null,
        4.5,
        "/products/demo.jpg",
        null,
        "Demo",
        Map.of(),
        stock,
        true);
  }
}
