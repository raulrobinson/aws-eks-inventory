package com.example.inventory.dto;

import java.util.List;

public record MicroserviceInventoryResponse(
        String account,
        String region,
        String cluster,
        String namespace,
        String type,
        String name,
        String image,
        Integer desiredReplicas,
        Integer readyReplicas,
        Integer availableReplicas,
        String status,
        List<String> services,
        List<String> ingressHosts,
        List<PodInventoryResponse> pods
) {}