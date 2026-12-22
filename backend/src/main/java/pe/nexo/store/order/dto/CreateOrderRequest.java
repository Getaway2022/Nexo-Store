package pe.nexo.store.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CreateOrderRequest(
    @NotBlank String customerName,
    @Email @NotBlank String email,
    @NotBlank String phone,
    @NotBlank String address,
    @NotBlank String city,
    @NotBlank String paymentMethod,
    String couponCode,
    @NotEmpty List<@Valid OrderItemRequest> items) {}
