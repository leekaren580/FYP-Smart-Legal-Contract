// Generated from com/contractautomation/parser/DSL.g4 by ANTLR 4.13.1
package com.contractautomation.parser;
import org.antlr.v4.runtime.tree.ParseTreeListener;

/**
 * This interface defines a complete listener for a parse tree produced by
 * {@link DSLParser}.
 */
public interface DSLListener extends ParseTreeListener {
	/**
	 * Enter a parse tree produced by {@link DSLParser#contract}.
	 * @param ctx the parse tree
	 */
	void enterContract(DSLParser.ContractContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#contract}.
	 * @param ctx the parse tree
	 */
	void exitContract(DSLParser.ContractContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#contractBody}.
	 * @param ctx the parse tree
	 */
	void enterContractBody(DSLParser.ContractBodyContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#contractBody}.
	 * @param ctx the parse tree
	 */
	void exitContractBody(DSLParser.ContractBodyContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#parties}.
	 * @param ctx the parse tree
	 */
	void enterParties(DSLParser.PartiesContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#parties}.
	 * @param ctx the parse tree
	 */
	void exitParties(DSLParser.PartiesContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#partyDeclaration}.
	 * @param ctx the parse tree
	 */
	void enterPartyDeclaration(DSLParser.PartyDeclarationContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#partyDeclaration}.
	 * @param ctx the parse tree
	 */
	void exitPartyDeclaration(DSLParser.PartyDeclarationContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#terms}.
	 * @param ctx the parse tree
	 */
	void enterTerms(DSLParser.TermsContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#terms}.
	 * @param ctx the parse tree
	 */
	void exitTerms(DSLParser.TermsContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#termDeclaration}.
	 * @param ctx the parse tree
	 */
	void enterTermDeclaration(DSLParser.TermDeclarationContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#termDeclaration}.
	 * @param ctx the parse tree
	 */
	void exitTermDeclaration(DSLParser.TermDeclarationContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#conditions}.
	 * @param ctx the parse tree
	 */
	void enterConditions(DSLParser.ConditionsContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#conditions}.
	 * @param ctx the parse tree
	 */
	void exitConditions(DSLParser.ConditionsContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#conditionDeclaration}.
	 * @param ctx the parse tree
	 */
	void enterConditionDeclaration(DSLParser.ConditionDeclarationContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#conditionDeclaration}.
	 * @param ctx the parse tree
	 */
	void exitConditionDeclaration(DSLParser.ConditionDeclarationContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#penalties}.
	 * @param ctx the parse tree
	 */
	void enterPenalties(DSLParser.PenaltiesContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#penalties}.
	 * @param ctx the parse tree
	 */
	void exitPenalties(DSLParser.PenaltiesContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#penaltyDeclaration}.
	 * @param ctx the parse tree
	 */
	void enterPenaltyDeclaration(DSLParser.PenaltyDeclarationContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#penaltyDeclaration}.
	 * @param ctx the parse tree
	 */
	void exitPenaltyDeclaration(DSLParser.PenaltyDeclarationContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#disputeResolution}.
	 * @param ctx the parse tree
	 */
	void enterDisputeResolution(DSLParser.DisputeResolutionContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#disputeResolution}.
	 * @param ctx the parse tree
	 */
	void exitDisputeResolution(DSLParser.DisputeResolutionContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#disputeDeclaration}.
	 * @param ctx the parse tree
	 */
	void enterDisputeDeclaration(DSLParser.DisputeDeclarationContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#disputeDeclaration}.
	 * @param ctx the parse tree
	 */
	void exitDisputeDeclaration(DSLParser.DisputeDeclarationContext ctx);
	/**
	 * Enter a parse tree produced by {@link DSLParser#value}.
	 * @param ctx the parse tree
	 */
	void enterValue(DSLParser.ValueContext ctx);
	/**
	 * Exit a parse tree produced by {@link DSLParser#value}.
	 * @param ctx the parse tree
	 */
	void exitValue(DSLParser.ValueContext ctx);
}