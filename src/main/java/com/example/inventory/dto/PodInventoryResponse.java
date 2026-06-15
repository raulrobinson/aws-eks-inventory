package com.example.inventory.dto;

public record PodInventoryResponse(
        String name,
        String phase,
        String nodeName,
        String reason,
        String message,
        Integer restartCount
) {}