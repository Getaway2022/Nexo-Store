package pe.nexo.store.product;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.Map;

public record ProductInput(
    @NotBlank String name,
    @NotBlank String sku,
    @NotBlank String category,
    @NotNull @Positive BigDecimal price,
    @Positive BigDecimal originalPrice,
    @NotNull @DecimalMin("0.0") @DecimalMax("5.0") Double rating,
    @NotBlank String image,
    String tag,
    @NotBlank String spec,
    Map<String, String> specifications,
    @NotNull @PositiveOrZero Integer stock,
    boolean inStock) {}
