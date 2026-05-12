package com.contractautomation.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class ContractSourceService {
    public List<String> loadSources(String type) {
        if (type == null) return List.of();
        String normalized = type.trim().toLowerCase(Locale.ROOT);
        String filename = switch (normalized) {
            case "loan" -> "loan.txt";
            case "consulting" -> "consulting.txt";
            default -> "";
        };
        if (filename.isBlank()) return List.of();
        Path base = Paths.get(System.getProperty("user.dir"));
        Path file = base.resolve("..").resolve(filename).normalize();
        try {
            return Files.readAllLines(file).stream()
                    .map(String::trim)
                    .filter(line -> !line.isBlank())
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return List.of();
        }
    }
}
