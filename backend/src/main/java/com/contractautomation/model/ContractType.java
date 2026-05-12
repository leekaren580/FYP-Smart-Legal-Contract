package com.contractautomation.model;

/**
 * Enumeration of supported contract types.
 */
public enum ContractType {
    PURCHASE("Purchase Agreement"),
    EMPLOYMENT("Employment Contract"),
    CONSULTING("Consulting Agreement"),
    LOAN("Loan Agreement"),
    RENTAL("Rental Agreement"),
    GENERAL("General Contract");
    
    private final String displayName;
    
    ContractType(String displayName) {
        this.displayName = displayName;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    /**
     * Get contract type from string representation.
     * Used for parsing and API requests.
     */
    public static ContractType fromString(String type) {
        if (type == null) return GENERAL;
        
        switch (type.toLowerCase()) {
            case "purchase":
            case "purchase_agreement":
                return PURCHASE;
            case "employment":
            case "employment_contract":
                return EMPLOYMENT;
            case "consulting":
            case "consulting_agreement":
                return CONSULTING;
            case "loan":
            case "loan_agreement":
                return LOAN;
            case "rental":
            case "rental_agreement":
                return RENTAL;
            default:
                return GENERAL;
        }
    }
}
