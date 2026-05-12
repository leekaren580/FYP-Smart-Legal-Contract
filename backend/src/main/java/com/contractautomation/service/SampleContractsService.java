package com.contractautomation.service;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class SampleContractsService {

    private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    public List<String> listSampleNames() {
        List<String> names = new ArrayList<>();

        try {
            Resource[] resources = resolver.getResources("classpath*:samples/*.dsl");
            for (Resource resource : resources) {
                String filename = resource.getFilename();
                if (filename != null) {
                    names.add(filename);
                }
            }
        } catch (IOException ignored) {
        }

        names.sort(Comparator.naturalOrder());
        return names;
    }

    public String loadSampleContent(String name) throws SampleNotFoundException {
        if (name == null || name.isBlank()) {
            throw new SampleNotFoundException("Sample name is required");
        }

        String normalized = name.endsWith(".dsl") ? name : name + ".dsl";

        try {
            Resource resource = resolver.getResource("classpath:samples/" + normalized);
            if (resource.exists() && resource.isReadable()) {
                try (var in = resource.getInputStream()) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        } catch (IOException ignored) {
        }

        throw new SampleNotFoundException("Sample not found: " + normalized);
    }

    public static class SampleNotFoundException extends Exception {
        public SampleNotFoundException(String message) {
            super(message);
        }
    }
}
