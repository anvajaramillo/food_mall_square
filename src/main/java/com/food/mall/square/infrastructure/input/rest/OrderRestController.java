package com.food.mall.square.infrastructure.input.rest;

import com.food.mall.square.application.dto.request.OrderRequestDto;
import com.food.mall.square.application.dto.response.OrderResponseDto;
import com.food.mall.square.application.handler.IOrderHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@AllArgsConstructor
@Tag(name = "Pedidos", description = "Gestión de los pedidos de los clientes")
public class OrderRestController {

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
}