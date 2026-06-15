package com.example.inventory.dto;

import java.time.Instant;

public record InventoryMetadataResponse(
        Instant lastRefresh,
        Integer totalServices,
        Integer totalClusters,
        Integer totalNamespaces
) {
}