package com.contractautomation.service;

import com.contractautomation.model.ContractAST;
import com.contractautomation.model.TranslationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Main service for translating DSL contracts to Solidity smart contracts.
 * Orchestrates the parsing and generation process with comprehensive error handling.
 */
@Service
public class DSLTranslationService {
    
    private static final Logger logger = LoggerFactory.getLogger(DSLTranslationService.class);
    
    private final DSLParserService parserService;
    private final SolidityGeneratorService generatorService;

    private static final Pattern ADDRESS_PATTERN = Pattern.compile("^0x[a-fA-F0-9]{40}$");
    private static final List<String> PLACEHOLDER_ADDRESSES = List.of(
            "0x0000000000000000000000000000000000000001",
            "0x0000000000000000000000000000000000000002",
            "0x0000000000000000000000000000000000000003",
            "0x0000000000000000000000000000000000000004"
    );
    
    @Autowired
    public DSLTranslationService(DSLParserService parserService, SolidityGeneratorService generatorService) {
        this.parserService = parserService;
        this.generatorService = generatorService;
    }
    
    /**
     * Translate DSL contract text to Solidity smart contract.
     * 
     * @param dslText The DSL contract text to translate
     * @return TranslationResult containing the generated Solidity code or errors
     */
    public TranslationResult translateDSLToSolidity(String dslText) {
        long startTime = System.currentTimeMillis();
        
        try {
            logger.info("Starting DSL translation process");
            
            // Step 1: Validate DSL syntax
            List<String> validationErrors = parserService.validateDSL(dslText);
            if (!validationErrors.isEmpty()) {
                logger.warn("DSL validation failed with {} errors", validationErrors.size());
                return TranslationResult.failure(validationErrors);
            }
            
            // Step 2: Parse DSL to AST
            ContractAST ast;
            try {
                ast = parserService.parseDSL(dslText);
                logger.debug("Successfully parsed DSL to AST: {}", ast.getContractName());
            } catch (DSLParserService.DSLParseException e) {
                logger.error("Failed to parse DSL", e);
                return TranslationResult.failure("Parsing failed: " + e.getMessage());
            }
            
            // Step 3: Generate Solidity code
            SolidityGeneratorService.SolidityGenerationResult generation;
            try {
                List<String> semanticErrors = validateSemantic(ast);
                if (!semanticErrors.isEmpty()) {
                    logger.warn("DSL semantic validation failed with {} errors", semanticErrors.size());
                    return TranslationResult.failure(semanticErrors);
                }

                generation = generatorService.generateSolidity(ast);
                logger.debug("Successfully generated Solidity code ({} characters)", generation.solidityCode().length());
            } catch (SolidityGeneratorService.SolidityGenerationException e) {
                logger.error("Failed to generate Solidity", e);
                return TranslationResult.failure("Generation failed: " + e.getMessage());
            }
            
            // Step 4: Create successful result
            TranslationResult result = TranslationResult.success(generation.solidityCode(), ast);
            result.setSolidityAst(generation.solidityAst());
            
            // Add any warnings based on contract analysis
            addWarningsIfNeeded(result, ast);
            
            // Set timing information
            long endTime = System.currentTimeMillis();
            result.setTranslationTimeMs(endTime - startTime);
            
            // Estimate gas usage (simplified estimation)
            result.setEstimatedGas(estimateGasUsage(generation.solidityCode()));
            
            logger.info("Successfully completed DSL translation in {}ms", result.getTranslationTimeMs());
            return result;
            
        } catch (Exception e) {
            logger.error("Unexpected error during DSL translation", e);
            TranslationResult result = TranslationResult.failure("Unexpected error: " + e.getMessage());
            result.setTranslationTimeMs(System.currentTimeMillis() - startTime);
            return result;
        }
    }

    private List<String> validateSemantic(ContractAST ast) {
        List<String> errors = new ArrayList<>();

        for (Map.Entry<String, String> entry : ast.getParties().entrySet()) {
            String role = entry.getKey();
            String address = entry.getValue();
            if (address == null || !ADDRESS_PATTERN.matcher(address).matches()) {
                errors.add("Invalid address for party '" + role + "': " + String.valueOf(address));
                continue;
            }
            if (isPlaceholderAddress(address)) {
                errors.add("Placeholder address for party '" + role + "': " + String.valueOf(address));
            }
        }

        for (Map.Entry<String, Object> entry : ast.getDisputeResolution().entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (key == null) continue;

            String lowerKey = key.toLowerCase();
            if (lowerKey.contains("address") || lowerKey.equals("arbitrator")) {
                String address = value == null ? null : value.toString();
                if (address == null || !ADDRESS_PATTERN.matcher(address).matches()) {
                    errors.add("Invalid address for dispute field '" + key + "': " + String.valueOf(address));
                }
            }
        }

        return errors;
    }

    private boolean isPlaceholderAddress(String address) {
        if (address == null) return false;
        return PLACEHOLDER_ADDRESSES.contains(address.toLowerCase());
    }
    
    /**
     * Validate DSL syntax only (without full translation).
     * 
     * @param dslText The DSL text to validate
     * @return TranslationResult with validation results
     */
    public TranslationResult validateDSL(String dslText) {
        long startTime = System.currentTimeMillis();
        
        try {
            List<String> errors = parserService.validateDSL(dslText);
            
            TranslationResult result;
            if (errors.isEmpty()) {
                result = new TranslationResult(true);
                result.addWarning("Validation passed - ready for translation");
            } else {
                result = TranslationResult.failure(errors);
            }
            
            result.setTranslationTimeMs(System.currentTimeMillis() - startTime);
            return result;
            
        } catch (Exception e) {
            logger.error("Unexpected error during DSL validation", e);
            TranslationResult result = TranslationResult.failure("Validation error: " + e.getMessage());
            result.setTranslationTimeMs(System.currentTimeMillis() - startTime);
            return result;
        }
    }
    
    /**
     * Parse DSL to AST without generating Solidity (for analysis purposes).
     * 
     * @param dslText The DSL text to parse
     * @return TranslationResult with AST information
     */
    public TranslationResult parseDSLToAST(String dslText) {
        long startTime = System.currentTimeMillis();
        
        try {
            ContractAST ast = parserService.parseDSL(dslText);
            
            TranslationResult result = new TranslationResult(true);
            result.setAst(ast);
            result.setContractName(ast.getContractName());
            result.setContractType(ast.getContractType());
            result.setTranslationTimeMs(System.currentTimeMillis() - startTime);
            
            return result;
            
        } catch (DSLParserService.DSLParseException e) {
            logger.error("Failed to parse DSL to AST", e);
            TranslationResult result = TranslationResult.failure("Parsing failed: " + e.getMessage());
            result.setTranslationTimeMs(System.currentTimeMillis() - startTime);
            return result;
        }
    }
    
    /**
     * Add warnings based on contract analysis.
     */
    private void addWarningsIfNeeded(TranslationResult result, ContractAST ast) {
        // Check for missing critical elements
        if (ast.getParties().isEmpty()) {
            result.addWarning("No parties defined - contract may not be enforceable");
        }
        
        if (ast.getTerms().isEmpty()) {
            result.addWarning("No terms defined - contract lacks business logic");
        }
        
        // Check for security considerations
        if (!ast.getConditions().getOrDefault("payment_required", false)) {
            result.addWarning("Payment not required - consider if this is intentional");
        }
        
        if (ast.getDisputeResolution().isEmpty()) {
            result.addWarning("No dispute resolution mechanism defined");
        }
        
        // Check for specific contract type requirements
        switch (ast.getContractType()) {
            case PURCHASE:
                if (!ast.getTerms().containsKey("price")) {
                    result.addWarning("Purchase contract without price definition");
                }
                break;
            case EMPLOYMENT:
                if (!ast.getTerms().containsKey("salary") && !ast.getTerms().containsKey("hourly_rate")) {
                    result.addWarning("Employment contract without compensation definition");
                }
                break;
            case LOAN:
                if (!ast.getTerms().containsKey("loan_amount")) {
                    result.addWarning("Loan contract without loan amount definition");
                }
                break;
        }
    }
    
    /**
     * Estimate gas usage for the generated Solidity code.
     * This is a simplified estimation based on code complexity.
     */
    private Long estimateGasUsage(String solidityCode) {
        if (solidityCode == null || solidityCode.isEmpty()) {
            return 0L;
        }
        
        // Base deployment cost
        long baseGas = 200000L;
        
        // Add gas based on code size (rough approximation)
        long codeGas = solidityCode.length() * 200L;
        
        // Add gas for functions (count function declarations)
        long functionCount = solidityCode.split("function ").length - 1;
        long functionGas = functionCount * 50000L;
        
        // Add gas for state variables (count variable declarations)
        long variableCount = solidityCode.split("(uint256|address|bool|string)").length - 1;
        long variableGas = variableCount * 20000L;
        
        return baseGas + codeGas + functionGas + variableGas;
    }
}
