package com.example.inventory.service;

import com.example.inventory.dto.MicroserviceInventoryResponse;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class InventoryCacheService {

    private final AtomicReference<List<MicroserviceInventoryResponse>> inventory =
            new AtomicReference<>(List.of());

    private final AtomicReference<Instant> lastRefresh =
            new AtomicReference<>();

    public List<MicroserviceInventoryResponse> getInventory() {
        return inventory.get();
    }

    public Instant getLastRefresh() {
        return lastRefresh.get();
    }

    public void update(List<MicroserviceInventoryResponse> data) {
        inventory.set(data);
        lastRefresh.set(Instant.now());
    }
}