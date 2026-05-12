package com.contractautomation.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;

/**
 * Abstract Syntax Tree representation of a parsed DSL contract.
 * This class represents the structured data extracted from DSL input.
 */
public class ContractAST {
    
    @JsonProperty("contract_name")
    private String contractName;
    
    @JsonProperty("parties")
    private Map<String, String> parties = new HashMap<>();
    
    @JsonProperty("terms")
    private Map<String, Object> terms = new HashMap<>();
    
    @JsonProperty("conditions")
    private Map<String, Boolean> conditions = new HashMap<>();
    
    @JsonProperty("penalties")
    private Map<String, String> penalties = new HashMap<>();
    
    @JsonProperty("dispute_resolution")
    private Map<String, Object> disputeResolution = new HashMap<>();
    
    // Constructors
    public ContractAST() {}
    
    public ContractAST(String contractName) {
        this.contractName = contractName;
    }
    
    // Getters and Setters
    public String getContractName() {
        return contractName;
    }
    
    public void setContractName(String contractName) {
        this.contractName = contractName;
    }
    
    public Map<String, String> getParties() {
        return parties;
    }
    
    public void setParties(Map<String, String> parties) {
        this.parties = parties != null ? parties : new HashMap<>();
    }
    
    public Map<String, Object> getTerms() {
        return terms;
    }
    
    public void setTerms(Map<String, Object> terms) {
        this.terms = terms != null ? terms : new HashMap<>();
    }
    
    public Map<String, Boolean> getConditions() {
        return conditions;
    }
    
    public void setConditions(Map<String, Boolean> conditions) {
        this.conditions = conditions != null ? conditions : new HashMap<>();
    }
    
    public Map<String, String> getPenalties() {
        return penalties;
    }
    
    public void setPenalties(Map<String, String> penalties) {
        this.penalties = penalties != null ? penalties : new HashMap<>();
    }
    
    public Map<String, Object> getDisputeResolution() {
        return disputeResolution;
    }
    
    public void setDisputeResolution(Map<String, Object> disputeResolution) {
        this.disputeResolution = disputeResolution != null ? disputeResolution : new HashMap<>();
    }
    
    // Utility methods
    public void addParty(String role, String address) {
        this.parties.put(role, address);
    }
    
    public void addTerm(String key, Object value) {
        this.terms.put(key, value);
    }
    
    public void addCondition(String key, Boolean value) {
        this.conditions.put(key, value);
    }
    
    public void addPenalty(String key, String value) {
        this.penalties.put(key, value);
    }
    
    public void addDisputeResolutionItem(String key, Object value) {
        this.disputeResolution.put(key, value);
    }
    
    /**
     * Determines the contract type based on the terms and conditions.
     * This is used for template selection during Solidity generation.
     */
    public ContractType getContractType() {
        // Analyze terms and conditions to determine contract type
        if (terms.containsKey("item") && terms.containsKey("price")) {
            return ContractType.PURCHASE;
        } else if (terms.containsKey("salary") || terms.containsKey("position")) {
            return ContractType.EMPLOYMENT;
        } else if (terms.containsKey("service_description") || terms.containsKey("hourly_rate")) {
            return ContractType.CONSULTING;
        } else if (terms.containsKey("loan_amount") || terms.containsKey("interest_rate")) {
            return ContractType.LOAN;
        } else if (terms.containsKey("property") || terms.containsKey("rent")) {
            return ContractType.RENTAL;
        }
        return ContractType.GENERAL;
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContractAST that = (ContractAST) o;
        return Objects.equals(contractName, that.contractName) &&
               Objects.equals(parties, that.parties) &&
               Objects.equals(terms, that.terms) &&
               Objects.equals(conditions, that.conditions) &&
               Objects.equals(penalties, that.penalties) &&
               Objects.equals(disputeResolution, that.disputeResolution);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(contractName, parties, terms, conditions, penalties, disputeResolution);
    }
    
    @Override
    public String toString() {
        return "ContractAST{" +
                "contractName='" + contractName + '\'' +
                ", parties=" + parties +
                ", terms=" + terms +
                ", conditions=" + conditions +
                ", penalties=" + penalties +
                ", disputeResolution=" + disputeResolution +
                '}';
    }
}