package com.example.inventory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "inventory")
public record InventoryProperties(
        List<AccountConfig> accounts,
        List<String> ignoredNamespaces
) {
    public record AccountConfig(
            String name,
            String region,
            String awsProfile
    ) {}
}