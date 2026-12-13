package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.request.OrderDeliveryRequestDto;
import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.dto.response.PageResponseDto;
import com.food.mall.square.application.handler.IOrderHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@AllArgsConstructor
@Tag(name = "Pedidos", description = "Gestión de los pedidos de los clientes")
public class OrderRestController {

    private static final int MAX_PAGE_SIZE = 50;

    private final IOrderHandler orderHandler;

    @Operation(summary = "Realizar pedido",
            description = "Crea un pedido en estado PENDIENTE con platos activos de un mismo restaurante. "
                    + "El cliente se toma del token y solo puede tener un pedido en proceso.")
    @ApiResponse(responseCode = "201", description = "Pedido creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es cliente")
    @ApiResponse(responseCode = "404", description = "El restaurante no existe, o uno o más platos no existen o no están disponibles en él")
    @ApiResponse(responseCode = "409", description = "El cliente ya tiene un pedido en proceso")
    @PreAuthorize("hasRole('CLIENT')")
    @PostMapping
    public ResponseEntity<OrderResponseDto> createOrder(@Valid @RequestBody OrderRequestDto orderRequestDto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderHandler.createOrder(orderRequestDto));
    }

    @ApiResponse(responseCode = "200", description = "Página de pedidos con su información de paginación (content puede venir vacío)")
    @ApiResponse(responseCode = "400", description = "Falta status, page o size, o tienen un valor inválido")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es empleado o no pertenece a este restaurante")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/restaurants/{restaurantId}")
    public ResponseEntity<PageResponseDto<OrderResponseDto>> getOrdersByStatus(
            @PathVariable @Min(value = 1, message = "El id del restaurante debe ser mayor a 0") Long restaurantId,
            @Parameter(example = "PENDIENTE") @RequestParam String status,
            @RequestParam @Min(value = 1, message = "La página debe ser mayor o igual a 1") Integer page,
            @RequestParam @Min(value = 1, message = "El tamaño de página debe ser mayor o igual a 1")
            @Max(value = MAX_PAGE_SIZE, message = "El tamaño de página no puede ser mayor a " + MAX_PAGE_SIZE) Integer size) {
        return ResponseEntity.ok(orderHandler.getOrdersByRestaurantAndStatus(restaurantId, status, page, size));
    }

    @Operation(summary = "Asignarse un pedido",
            description = "El empleado del token se asigna como chef de un pedido PENDIENTE de su restaurante "
                    + "y el pedido pasa a EN_PREPARACION. Responde la primera página (10) de pedidos en preparación del restaurante.")
    @ApiResponse(responseCode = "200", description = "Pedido asignado; página de pedidos en preparación")
    @ApiResponse(responseCode = "400", description = "El id del pedido no es válido")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es empleado o no pertenece al restaurante del pedido")
    @ApiResponse(responseCode = "404", description = "El pedido no existe")
    @ApiResponse(responseCode = "409", description = "El pedido no está en estado PENDIENTE")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @PatchMapping("/{orderId}/statuses/in-preparation")
    public ResponseEntity<PageResponseDto<OrderResponseDto>> markOrderAsInPreparation(
            @PathVariable @Min(value = 1, message = "El id del pedido debe ser mayor a 0") Long orderId) {
        return ResponseEntity.ok(orderHandler.markOrderAsInPreparation(orderId));
    }

    @Operation(summary = "Marcar pedido como listo",
            description = "Pasa un pedido de EN_PREPARACION a LISTO y le envía al cliente un SMS con el PIN "
                    + "para reclamarlo. Si el SMS no se puede enviar, el pedido no cambia de estado.")
    @ApiResponse(responseCode = "204", description = "Pedido listo y cliente notificado")
    @ApiResponse(responseCode = "400", description = "El id del pedido no es válido")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es empleado o no pertenece al restaurante del pedido")
    @ApiResponse(responseCode = "404", description = "El pedido o su cliente no existen")
    @ApiResponse(responseCode = "409", description = "El pedido no está en estado EN_PREPARACION")
    @ApiResponse(responseCode = "503", description = "No se pudo enviar el SMS al cliente")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @PatchMapping("/{orderId}/statuses/ready")
    public ResponseEntity<Void> markOrderAsReady(
            @PathVariable @Min(value = 1, message = "El id del pedido debe ser mayor a 0") Long orderId) {
        orderHandler.markOrderAsReady(orderId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Entregar pedido",
            description = "Pasa un pedido de LISTO a ENTREGADO cuando el empleado digita el PIN que el cliente "
                    + "recibió por SMS.")
    @ApiResponse(responseCode = "204", description = "Pedido entregado")
    @ApiResponse(responseCode = "400", description = "El id del pedido no es válido, falta el PIN, no tiene 4 dígitos o no coincide")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es empleado o no pertenece al restaurante del pedido")
    @ApiResponse(responseCode = "404", description = "El pedido no existe")
    @ApiResponse(responseCode = "409", description = "El pedido no está en estado LISTO")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @PatchMapping("/{orderId}/statuses/delivered")
    public ResponseEntity<Void> markOrderAsDelivered(
            @PathVariable @Min(value = 1, message = "El id del pedido debe ser mayor a 0") Long orderId,
            @Valid @RequestBody OrderDeliveryRequestDto delivery) {
        orderHandler.markOrderAsDelivered(orderId, delivery);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Cancelar pedido",
            description = "El cliente cancela su propio pedido. Solo se puede cancelar mientras está PENDIENTE.")
    @ApiResponse(responseCode = "204", description = "Pedido cancelado")
    @ApiResponse(responseCode = "400", description = "El id del pedido no es válido")
    @ApiResponse(responseCode = "401", description = "Falta el token o no es válido")
    @ApiResponse(responseCode = "403", description = "El usuario no es cliente o el pedido no es suyo")
    @ApiResponse(responseCode = "404", description = "El pedido no existe")
    @ApiResponse(responseCode = "409", description = "El pedido ya no está PENDIENTE y no puede cancelarse")
    @PreAuthorize("hasRole('CLIENT')")
    @PatchMapping("/{orderId}/statuses/cancelled")
    public ResponseEntity<Void> markOrderAsCancelled(
            @PathVariable @Min(value = 1, message = "El id del pedido debe ser mayor a 0") Long orderId) {
        orderHandler.markOrderAsCancelled(orderId);
        return ResponseEntity.noContent().build();
    }
}