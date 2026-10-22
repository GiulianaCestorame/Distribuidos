package com.grupo6.trabajodssd.api.cloud.dto;

public record LiberarRequest(
        Long recursoId,
        Integer cantidad,
        boolean esConsumible
) {}