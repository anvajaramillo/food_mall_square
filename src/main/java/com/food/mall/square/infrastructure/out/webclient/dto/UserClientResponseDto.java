package com.food.mall.square.infrastructure.out.webclient.dto;

import java.time.LocalDate;

public record UserClientResponseDto(
        Long id,
        String name,
        String lastName,
        String documentId,
        String phoneNumber,
        LocalDate birthday,
        String email,
        String role
) {}
