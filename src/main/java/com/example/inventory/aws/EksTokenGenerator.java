package com.example.inventory.aws;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;

public class EksTokenGenerator {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String generateToken(String clusterName,
                                String awsProfile,
                                String region) {
        try {
            Process process = new ProcessBuilder(List.of(
                    "aws",
                    "eks",
                    "get-token",
                    "--cluster-name",
                    clusterName,
                    "--profile",
                    awsProfile,
                    "--region",
                    region
            ))
                    .redirectErrorStream(true)
                    .start();

            String output = new String(
                    process.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            int exitCode = process.waitFor();

            if (exitCode != 0) {
                throw new IllegalStateException(
                        "Error generating EKS token. ExitCode=" + exitCode + ", Output=" + output
                );
            }

            JsonNode root = objectMapper.readTree(output);

            String token = root.path("status")
                    .path("token")
                    .asText();

            if (token == null || token.isBlank()) {
                throw new IllegalStateException("EKS token not found. Output=" + output);
            }

            return token;

        } catch (Exception e) {
            throw new IllegalStateException("Cannot generate EKS token using AWS CLI", e);
        }
    }
}