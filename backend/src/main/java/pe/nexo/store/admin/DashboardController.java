package pe.nexo.store.admin;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.nexo.store.order.CustomerOrder;
import pe.nexo.store.order.OrderRepository;
import pe.nexo.store.order.OrderStatus;
import pe.nexo.store.product.ProductRepository;

@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController {
  private final OrderRepository orders;
  private final ProductRepository products;

  public DashboardController(OrderRepository o, ProductRepository p) {
    orders = o;
    products = p;
  }

  public record MonthSale(String month, BigDecimal total) {}

  public record Recent(
      Long id,
      String orderNumber,
      String customerName,
      BigDecimal total,
      String status,
      LocalDateTime createdAt) {}

  public record Stats(
      BigDecimal revenue,
      long orders,
      long customers,
      long lowStock,
      List<MonthSale> monthlySales,
      List<Recent> recentOrders) {}

  @GetMapping
  public Stats stats() {
    List<CustomerOrder> all = orders.findAll();
    BigDecimal revenue =
        all.stream()
            .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
            .map(CustomerOrder::getTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    long customers = all.stream().map(CustomerOrder::getEmail).distinct().count();
    long low = products.findAll().stream().filter(p -> !p.isInStock()).count();
    YearMonth now = YearMonth.now();
    List<MonthSale> months = new ArrayList<>();
    for (int i = 5; i >= 0; i--) {
      YearMonth t = now.minusMonths(i);
      BigDecimal total =
          all.stream()
              .filter(o ->
                  o.getStatus() != OrderStatus.CANCELLED
                      && YearMonth.from(o.getCreatedAt()).equals(t))
              .map(CustomerOrder::getTotal)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
      String label = t.getMonth().getDisplayName(TextStyle.SHORT, new Locale("es", "PE"));
      months.add(new MonthSale(label.substring(0, 1).toUpperCase() + label.substring(1), total));
    }
    List<Recent> recent =
        all.stream()
            .sorted(Comparator.comparing(CustomerOrder::getCreatedAt).reversed())
            .limit(5)
            .map(o ->
                new Recent(
                    o.getId(),
                    o.getOrderNumber(),
                    o.getCustomerName(),
                    o.getTotal(),
                    o.getStatus().name(),
                    o.getCreatedAt()))
            .toList();
    return new Stats(revenue, all.size(), customers, low, months, recent);
  }
}
