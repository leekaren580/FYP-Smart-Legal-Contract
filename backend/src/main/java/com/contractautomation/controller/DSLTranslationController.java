package com.contractautomation.controller;

import com.contractautomation.model.TranslationResult;
import com.contractautomation.service.ContractSourceService;
import com.contractautomation.service.DSLTranslationService;
import com.contractautomation.service.FilingToDslService;
import com.contractautomation.service.RemoteDocumentFetchService;
import com.contractautomation.service.SampleContractsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;

/**
 * REST controller for DSL to Solidity translation endpoints.
 * Provides HTTP API for the deterministic contract translation service.
 */
@RestController
@RequestMapping("/api/contracts")
public class DSLTranslationController {
    
    private static final Logger logger = LoggerFactory.getLogger(DSLTranslationController.class);
    
    private final DSLTranslationService translationService;
    private final SampleContractsService sampleContractsService;
    private final RemoteDocumentFetchService remoteDocumentFetchService;
    private final FilingToDslService filingToDslService;
    private final ContractSourceService contractSourceService;
    private final long maxInputSize;
    
    @Autowired
    public DSLTranslationController(
            DSLTranslationService translationService,
            SampleContractsService sampleContractsService,
            RemoteDocumentFetchService remoteDocumentFetchService,
            FilingToDslService filingToDslService,
            ContractSourceService contractSourceService,
            @Value("${app.translation.max-input-size:50000}") long maxInputSize
    ) {
        this.translationService = translationService;
        this.sampleContractsService = sampleContractsService;
        this.remoteDocumentFetchService = remoteDocumentFetchService;
        this.filingToDslService = filingToDslService;
        this.contractSourceService = contractSourceService;
        this.maxInputSize = Math.max(1, maxInputSize);
    }
    
    /**
     * Translate DSL contract to Solidity smart contract.
     * 
     * @param request Translation request containing DSL text
     * @return TranslationResult with generated Solidity code or errors
     */
    @PostMapping("/translate")
    public ResponseEntity<TranslationResult> translateDSL(@Valid @RequestBody TranslationRequest request) {
        logger.info("Received DSL translation request");
        
        try {
            ResponseEntity<TranslationResult> sizeResult = enforceSize(request.getDslText());
            if (sizeResult != null) {
                return sizeResult;
            }
            TranslationResult result = translationService.translateDSLToSolidity(request.getDslText());
            
            if (result.isSuccess()) {
                logger.info("Translation successful for contract: {}", result.getContractName());
                return ResponseEntity.ok(result);
            } else {
                logger.warn("Translation failed with {} errors", result.getErrors().size());
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Unexpected error in translation endpoint", e);
            TranslationResult errorResult = TranslationResult.failure("Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResult);
        }
    }

    @PostMapping(value = "/translate-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TranslationResult> translateDSLUpload(@RequestParam("file") MultipartFile file) {
        logger.info("Received DSL translation upload request");

        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(TranslationResult.failure("Uploaded file is empty"));
            }
            if (file.getSize() > maxInputSize) {
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                        .body(TranslationResult.failure("DSL input exceeds size limit"));
            }
            String dslText = new String(file.getBytes(), StandardCharsets.UTF_8);
            ResponseEntity<TranslationResult> sizeResult = enforceSize(dslText);
            if (sizeResult != null) {
                return sizeResult;
            }
            TranslationResult result = translationService.translateDSLToSolidity(dslText);

            if (result.isSuccess()) {
                return ResponseEntity.ok(result);
            }
            return ResponseEntity.badRequest().body(result);
        } catch (Exception e) {
            logger.error("Unexpected error in translation upload endpoint", e);
            TranslationResult errorResult = TranslationResult.failure("Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResult);
        }
    }
    
    /**
     * Validate DSL syntax without generating Solidity.
     * 
     * @param request Validation request containing DSL text
     * @return Validation result
     */
    @PostMapping("/validate")
    public ResponseEntity<TranslationResult> validateDSL(@Valid @RequestBody ValidationRequest request) {
        logger.info("Received DSL validation request");
        
        try {
            ResponseEntity<TranslationResult> sizeResult = enforceSize(request.getDslText());
            if (sizeResult != null) {
                return sizeResult;
            }
            TranslationResult result = translationService.validateDSL(request.getDslText());
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("Unexpected error in validation endpoint", e);
            TranslationResult errorResult = TranslationResult.failure("Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResult);
        }
    }
    
    /**
     * Parse DSL to AST without generating Solidity (for analysis).
     * 
     * @param request Parse request containing DSL text
     * @return Parse result with AST information
     */
    @PostMapping("/parse")
    public ResponseEntity<TranslationResult> parseDSL(@Valid @RequestBody ParseRequest request) {
        logger.info("Received DSL parse request");
        
        try {
            ResponseEntity<TranslationResult> sizeResult = enforceSize(request.getDslText());
            if (sizeResult != null) {
                return sizeResult;
            }
            TranslationResult result = translationService.parseDSLToAST(request.getDslText());
            
            if (result.isSuccess()) {
                return ResponseEntity.ok(result);
            } else {
                return ResponseEntity.badRequest().body(result);
            }
            
        } catch (Exception e) {
            logger.error("Unexpected error in parse endpoint", e);
            TranslationResult errorResult = TranslationResult.failure("Internal server error");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResult);
        }
    }
    
    /**
     * Health check endpoint.
     * 
     * @return Service health status
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        return ResponseEntity.ok(Map.of(
            "status", "healthy",
            "service", "DSL Translation Service",
            "version", "1.0.0",
            "timestamp", System.currentTimeMillis()
        ));
    }
    
    /**
     * Get service information and supported contract types.
     * 
     * @return Service information
     */
    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> getServiceInfo() {
        return ResponseEntity.ok(Map.of(
            "service", "DSL to Solidity Translator",
            "description", "Deterministic rule-based translation of DSL contracts to Solidity smart contracts",
            "version", "1.0.0",
            "supportedContractTypes", new String[]{
                "PURCHASE", "EMPLOYMENT", "CONSULTING", "LOAN", "RENTAL", "GENERAL"
            },
            "features", new String[]{
                "Deterministic translation",
                "Rule-based parsing",
                "Template-driven generation",
                "Comprehensive validation",
                "Gas estimation"
            }
        ));
    }

    @GetMapping("/samples")
    public ResponseEntity<Map<String, Object>> listSamples() {
        return ResponseEntity.ok(Map.of(
            "count", sampleContractsService.listSampleNames().size(),
            "samples", sampleContractsService.listSampleNames()
        ));
    }

    @GetMapping("/sources")
    public ResponseEntity<Map<String, Object>> listSources(@RequestParam("type") String type) {
        List<String> sources = contractSourceService.loadSources(type);
        return ResponseEntity.ok(Map.of(
                "type", type,
                "count", sources.size(),
                "sources", sources
        ));
    }

    @GetMapping("/samples/{name}")
    public ResponseEntity<Map<String, Object>> getSample(@PathVariable("name") String name) {
        try {
            String content = sampleContractsService.loadSampleContent(name);
            return ResponseEntity.ok(Map.of(
                "name", name,
                "content", content
            ));
        } catch (SampleContractsService.SampleNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "error", e.getMessage()
            ));
        } catch (Exception e) {
            logger.error("Unexpected error in get sample endpoint", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "error", "Internal server error"
            ));
        }
    }

    @PostMapping("/fetch-url")
    public ResponseEntity<Map<String, Object>> fetchUrl(@Valid @RequestBody FetchUrlRequest request) {
        String url = request.getUrl();
        logger.info("Received fetch-url request");
        try {
            RemoteDocumentFetchService.FetchedDocument doc = remoteDocumentFetchService.fetch(url, request.getUserAgent());
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "url", doc.url(),
                    "contentType", doc.contentType(),
                    "content", doc.content()
            ));
        } catch (RemoteDocumentFetchService.FetchException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()
            ));
        } catch (Exception e) {
            logger.error("Unexpected error in fetch-url endpoint", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "success", false,
                    "error", "Internal server error"
            ));
        }
    }

    @PostMapping("/translate-url")
    public ResponseEntity<Map<String, Object>> translateUrl(@Valid @RequestBody FetchUrlRequest request) {
        logger.info("Received translate-url request");
        try {
            RemoteDocumentFetchService.FetchedDocument doc = remoteDocumentFetchService.fetch(request.getUrl(), request.getUserAgent());
            FilingToDslService.GeneratedDslDetails generated = filingToDslService.convertFromUrl(
                    doc.url(),
                    doc.content(),
                    doc.contentType(),
                    request.getContractType(),
                    request.getOverrides()
            );

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("dsl_text", generated.dslText());
            body.put("contract_type", generated.contractType());
            body.put("required_fields", generated.requiredFields());
            body.put("missing_fields", generated.missingFields());
            body.put("extracted_terms", generated.extractedTerms());

            if (!generated.missingFields().isEmpty()) {
                return ResponseEntity.ok(body);
            }

            TranslationResult result = translationService.translateDSLToSolidity(generated.dslText());
            body.put("translation", result);

            if (result.isSuccess()) {
                return ResponseEntity.ok(body);
            }
            return ResponseEntity.badRequest().body(body);
        } catch (RemoteDocumentFetchService.FetchException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", e.getMessage()
            ));
        } catch (Exception e) {
            logger.error("Unexpected error in translate-url endpoint", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                    "error", "Internal server error"
            ));
        }
    }

    private ResponseEntity<TranslationResult> enforceSize(String dslText) {
        if (dslText == null) {
            return ResponseEntity.badRequest().body(TranslationResult.failure("DSL text cannot be blank"));
        }
        if (dslText.length() > maxInputSize) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(TranslationResult.failure("DSL input exceeds size limit"));
        }
        return null;
    }
    
    // Request DTOs
    
    /**
     * Request object for DSL translation.
     */
    public static class TranslationRequest {
        @NotBlank(message = "DSL text cannot be blank")
        private String dslText;
        
        public String getDslText() {
            return dslText;
        }
        
        public void setDslText(String dslText) {
            this.dslText = dslText;
        }
    }
    
    /**
     * Request object for DSL validation.
     */
    public static class ValidationRequest {
        @NotBlank(message = "DSL text cannot be blank")
        private String dslText;
        
        public String getDslText() {
            return dslText;
        }
        
        public void setDslText(String dslText) {
            this.dslText = dslText;
        }
    }
    
    /**
     * Request object for DSL parsing.
     */
    public static class ParseRequest {
        @NotBlank(message = "DSL text cannot be blank")
        private String dslText;
        
        public String getDslText() {
            return dslText;
        }
        
        public void setDslText(String dslText) {
            this.dslText = dslText;
        }
    }

    public static class FetchUrlRequest {
        @NotBlank(message = "URL cannot be blank")
        private String url;

        private String userAgent;
        private String contractType;
        private Map<String, String> overrides;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getUserAgent() {
            return userAgent;
        }

        public void setUserAgent(String userAgent) {
            this.userAgent = userAgent;
        }

        public String getContractType() {
            return contractType;
        }

        public void setContractType(String contractType) {
            this.contractType = contractType;
        }

        public Map<String, String> getOverrides() {
            return overrides == null ? Map.of() : overrides;
        }

        public void setOverrides(Map<String, String> overrides) {
            this.overrides = overrides;
        }
    }
}
