package com.example.inventory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryRefreshScheduler {

    private final EksInventoryService eksInventoryService;
    private final InventoryCacheService cacheService;

    @Scheduled(fixedDelayString = "${inventory.refresh-ms:60000}")
    public void refresh() {
        log.info("Refreshing EKS inventory...");

        var inventory = eksInventoryService.inventory()
                .collectList()
                .block();

        cacheService.update(inventory);

        assert inventory != null;
        log.info("EKS inventory refreshed. Total={}",
                inventory.size());
    }
}