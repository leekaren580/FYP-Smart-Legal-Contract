package com.contractautomation.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

/**
 * Result of DSL to Solidity translation process.
 * Contains the generated Solidity code, metadata, and any warnings or errors.
 */
public class TranslationResult {
    
    @JsonProperty("success")
    private boolean success;
    
    @JsonProperty("solidity_code")
    private String solidityCode;
    
    @JsonProperty("contract_name")
    private String contractName;
    
    @JsonProperty("contract_type")
    private ContractType contractType;
    
    @JsonProperty("compilation_target")
    private String compilationTarget = "^0.8.19";
    
    @JsonProperty("estimated_gas")
    private Long estimatedGas;
    
    @JsonProperty("warnings")
    private List<String> warnings = new ArrayList<>();
    
    @JsonProperty("errors")
    private List<String> errors = new ArrayList<>();
    
    @JsonProperty("translation_time_ms")
    private long translationTimeMs;
    
    @JsonProperty("timestamp")
    private LocalDateTime timestamp;
    
    @JsonProperty("ast")
    private ContractAST ast;

    @JsonProperty("solidity_ast")
    private Object solidityAst;
    
    // Constructors
    public TranslationResult() {
        this.timestamp = LocalDateTime.now();
    }
    
    public TranslationResult(boolean success) {
        this();
        this.success = success;
    }
    
    // Static factory methods
    public static TranslationResult success(String solidityCode, ContractAST ast) {
        TranslationResult result = new TranslationResult(true);
        result.setSolidityCode(solidityCode);
        result.setAst(ast);
        result.setContractName(ast.getContractName());
        result.setContractType(ast.getContractType());
        return result;
    }
    
    public static TranslationResult failure(List<String> errors) {
        TranslationResult result = new TranslationResult(false);
        result.setErrors(errors);
        return result;
    }
    
    public static TranslationResult failure(String error) {
        TranslationResult result = new TranslationResult(false);
        result.addError(error);
        return result;
    }
    
    // Getters and Setters
    public boolean isSuccess() {
        return success;
    }
    
    public void setSuccess(boolean success) {
        this.success = success;
    }
    
    public String getSolidityCode() {
        return solidityCode;
    }
    
    public void setSolidityCode(String solidityCode) {
        this.solidityCode = solidityCode;
    }
    
    public String getContractName() {
        return contractName;
    }
    
    public void setContractName(String contractName) {
        this.contractName = contractName;
    }
    
    public ContractType getContractType() {
        return contractType;
    }
    
    public void setContractType(ContractType contractType) {
        this.contractType = contractType;
    }
    
    public String getCompilationTarget() {
        return compilationTarget;
    }
    
    public void setCompilationTarget(String compilationTarget) {
        this.compilationTarget = compilationTarget;
    }
    
    public Long getEstimatedGas() {
        return estimatedGas;
    }
    
    public void setEstimatedGas(Long estimatedGas) {
        this.estimatedGas = estimatedGas;
    }
    
    public List<String> getWarnings() {
        return warnings;
    }
    
    public void setWarnings(List<String> warnings) {
        this.warnings = warnings != null ? warnings : new ArrayList<>();
    }
    
    public List<String> getErrors() {
        return errors;
    }
    
    public void setErrors(List<String> errors) {
        this.errors = errors != null ? errors : new ArrayList<>();
    }
    
    public long getTranslationTimeMs() {
        return translationTimeMs;
    }
    
    public void setTranslationTimeMs(long translationTimeMs) {
        this.translationTimeMs = translationTimeMs;
    }
    
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
    
    public ContractAST getAst() {
        return ast;
    }
    
    public void setAst(ContractAST ast) {
        this.ast = ast;
    }

    public Object getSolidityAst() {
        return solidityAst;
    }

    public void setSolidityAst(Object solidityAst) {
        this.solidityAst = solidityAst;
    }
    
    // Utility methods
    public void addWarning(String warning) {
        this.warnings.add(warning);
    }
    
    public void addError(String error) {
        this.errors.add(error);
        this.success = false;
    }
    
    public boolean hasWarnings() {
        return !warnings.isEmpty();
    }
    
    public boolean hasErrors() {
        return !errors.isEmpty();
    }
}
