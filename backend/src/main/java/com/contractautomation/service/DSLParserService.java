package com.contractautomation.service;

import com.contractautomation.model.ContractAST;
import com.contractautomation.parser.DSLLexer;
import com.contractautomation.parser.DSLParser;
import com.contractautomation.parser.DSLBaseListener;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Service for parsing DSL contract text into structured ContractAST objects.
 * Uses ANTLR-generated parser for deterministic, rule-based parsing.
 */
@Service
public class DSLParserService {
    
    private static final Logger logger = LoggerFactory.getLogger(DSLParserService.class);
    
    /**
     * Parse DSL contract text into a ContractAST object.
     * 
     * @param dslText The DSL contract text to parse
     * @return ContractAST object representing the parsed contract
     * @throws DSLParseException if parsing fails
     */
    public ContractAST parseDSL(String dslText) throws DSLParseException {
        if (dslText == null || dslText.trim().isEmpty()) {
            throw new DSLParseException("DSL text cannot be null or empty");
        }
        
        try {
            CharStream input = CharStreams.fromString(dslText);
            
            // Create lexer
            DSLLexer lexer = new DSLLexer(input);
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            
            // Create parser
            DSLParser parser = new DSLParser(tokens);
            
            // Add error listener to collect parsing errors
            List<String> errors = new ArrayList<>();
            parser.addErrorListener(new BaseErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                                      int line, int charPositionInLine, String msg, RecognitionException e) {
                    errors.add(String.format("Line %d:%d - %s", line, charPositionInLine, msg));
                }
            });
            
            // Parse the contract
            DSLParser.ContractContext contractContext = parser.contract();
            
            // Check for parsing errors
            if (!errors.isEmpty()) {
                throw new DSLParseException("Parsing errors: " + String.join("; ", errors));
            }
            
            // Build AST using listener
            ContractASTBuilder astBuilder = new ContractASTBuilder();
            ParseTreeWalker walker = new ParseTreeWalker();
            walker.walk(astBuilder, contractContext);
            
            ContractAST ast = astBuilder.getContractAST();
            logger.debug("Successfully parsed contract: {}", ast.getContractName());
            
            return ast;
            
        } catch (Exception e) {
            logger.error("Failed to parse DSL text", e);
            throw new DSLParseException("Failed to parse DSL: " + e.getMessage(), e);
        }
    }
    
    /**
     * Validate DSL syntax without full parsing.
     * 
     * @param dslText The DSL text to validate
     * @return List of validation errors (empty if valid)
     */
    public List<String> validateDSL(String dslText) {
        List<String> errors = new ArrayList<>();
        
        if (dslText == null || dslText.trim().isEmpty()) {
            errors.add("DSL text cannot be null or empty");
            return errors;
        }
        
        try {
            CharStream input = CharStreams.fromString(dslText);
            DSLLexer lexer = new DSLLexer(input);
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            DSLParser parser = new DSLParser(tokens);
            
            parser.addErrorListener(new BaseErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                                      int line, int charPositionInLine, String msg, RecognitionException e) {
                    errors.add(String.format("Line %d:%d - %s", line, charPositionInLine, msg));
                }
            });
            
            parser.contract();
            
        } catch (Exception e) {
            errors.add("Validation error: " + e.getMessage());
        }
        
        return errors;
    }
    
    /**
     * ANTLR listener for building ContractAST from parse tree.
     */
    private static class ContractASTBuilder extends DSLBaseListener {
        private ContractAST contractAST;
        private String currentSection;
        
        public ContractAST getContractAST() {
            return contractAST;
        }
        
        @Override
        public void enterContract(DSLParser.ContractContext ctx) {
            String contractName = ctx.IDENTIFIER().getText();
            contractAST = new ContractAST(contractName);
        }
        
        @Override
        public void enterParties(DSLParser.PartiesContext ctx) {
            currentSection = "parties";
        }
        
        @Override
        public void enterPartyDeclaration(DSLParser.PartyDeclarationContext ctx) {
            if ("parties".equals(currentSection)) {
                String role = ctx.IDENTIFIER().getText();
                Object value = parseValue(ctx.value());
                contractAST.addParty(role, value.toString());
            }
        }
        
        @Override
        public void enterTerms(DSLParser.TermsContext ctx) {
            currentSection = "terms";
        }
        
        @Override
        public void enterTermDeclaration(DSLParser.TermDeclarationContext ctx) {
            if ("terms".equals(currentSection)) {
                String key = ctx.IDENTIFIER().getText();
                Object value = parseValue(ctx.value());
                contractAST.addTerm(key, value);
            }
        }
        
        @Override
        public void enterConditions(DSLParser.ConditionsContext ctx) {
            currentSection = "conditions";
        }
        
        @Override
        public void enterConditionDeclaration(DSLParser.ConditionDeclarationContext ctx) {
            if ("conditions".equals(currentSection)) {
                String key = ctx.IDENTIFIER().getText();
                Object value = parseValue(ctx.value());
                Boolean boolValue = false;
                if (value instanceof Boolean) {
                    boolValue = (Boolean) value;
                } else if (value instanceof String) {
                    boolValue = Boolean.parseBoolean((String) value);
                }
                contractAST.addCondition(key, boolValue);
            }
        }
        
        @Override
        public void enterPenalties(DSLParser.PenaltiesContext ctx) {
            currentSection = "penalties";
        }
        
        @Override
        public void enterPenaltyDeclaration(DSLParser.PenaltyDeclarationContext ctx) {
            if ("penalties".equals(currentSection)) {
                String key = ctx.IDENTIFIER().getText();
                Object value = parseValue(ctx.value());
                contractAST.addPenalty(key, value.toString());
            }
        }
        
        @Override
        public void enterDisputeResolution(DSLParser.DisputeResolutionContext ctx) {
            currentSection = "dispute_resolution";
        }
        
        @Override
        public void enterDisputeDeclaration(DSLParser.DisputeDeclarationContext ctx) {
            if ("dispute_resolution".equals(currentSection)) {
                String key = ctx.IDENTIFIER().getText();
                Object value = parseValue(ctx.value());
                contractAST.addDisputeResolutionItem(key, value);
            }
        }
        
        private Object parseValue(DSLParser.ValueContext ctx) {
            if (ctx.STRING() != null) {
                String str = ctx.STRING().getText();
                return str.substring(1, str.length() - 1); // Remove quotes
            } else if (ctx.NUMBER() != null) {
                String num = ctx.NUMBER().getText();
                return num.contains(".") ? Double.parseDouble(num) : Long.parseLong(num);
            } else if (ctx.ADDRESS() != null) {
                return ctx.ADDRESS().getText();
            } else if (ctx.BOOLEAN() != null) {
                return Boolean.parseBoolean(ctx.BOOLEAN().getText());
            } else if (ctx.IDENTIFIER() != null) {
                return ctx.IDENTIFIER().getText();
            }
            return ctx.getText();
        }
    }
    
    /**
     * Exception thrown when DSL parsing fails.
     */
    public static class DSLParseException extends Exception {
        public DSLParseException(String message) {
            super(message);
        }
        
        public DSLParseException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
