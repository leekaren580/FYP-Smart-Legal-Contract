package com.contractautomation.service;

import com.contractautomation.model.ContractAST;
import com.contractautomation.solidity.SolidityAstBuilder;
import com.contractautomation.solidity.SolidityCodePrinter;
import com.contractautomation.solidity.ast.SoliditySourceUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SolidityGeneratorService {
    
    private static final Logger logger = LoggerFactory.getLogger(SolidityGeneratorService.class);
    
    private final SolidityAstBuilder astBuilder;
    private final SolidityCodePrinter printer;

    public SolidityGeneratorService() {
        this.astBuilder = new SolidityAstBuilder();
        this.printer = new SolidityCodePrinter();
    }
    
    /**
     * Generate Solidity code from a ContractAST.
     * 
     * @param ast The parsed contract AST
     * @return Generated Solidity code
     * @throws SolidityGenerationException if generation fails
     */
    public SolidityGenerationResult generateSolidity(ContractAST ast) throws SolidityGenerationException {
        if (ast == null) {
            throw new SolidityGenerationException("ContractAST cannot be null");
        }

        try {
            logger.debug("Generating Solidity for contract: {}", ast.getContractName());

            SoliditySourceUnit unit = astBuilder.build(ast);
            String solidityCode = printer.print(unit);
            logger.debug("Successfully generated Solidity code ({} characters)", solidityCode.length());
            return new SolidityGenerationResult(solidityCode, unit.toMap());
        } catch (Exception e) {
            logger.error("Failed to generate Solidity code", e);
            throw new SolidityGenerationException("Failed to generate Solidity: " + e.getMessage(), e);
        }
    }

    public record SolidityGenerationResult(String solidityCode, Object solidityAst) {
    }
    
    /**
     * Exception thrown when Solidity generation fails.
     */
    public static class SolidityGenerationException extends Exception {
        public SolidityGenerationException(String message) {
            super(message);
        }
        
        public SolidityGenerationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
