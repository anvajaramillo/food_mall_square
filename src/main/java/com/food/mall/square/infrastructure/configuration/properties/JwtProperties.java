package com.food.mall.square.infrastructure.configuration.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

// square only validates tokens, so it only needs the shared secret
@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(String secret) {}