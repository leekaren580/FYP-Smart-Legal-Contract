// Generated from com/contractautomation/parser/DSL.g4 by ANTLR 4.13.1
package com.contractautomation.parser;
import org.antlr.v4.runtime.tree.ParseTreeVisitor;

/**
 * This interface defines a complete generic visitor for a parse tree produced
 * by {@link DSLParser}.
 *
 * @param <T> The return type of the visit operation. Use {@link Void} for
 * operations with no return type.
 */
public interface DSLVisitor<T> extends ParseTreeVisitor<T> {
	/**
	 * Visit a parse tree produced by {@link DSLParser#contract}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitContract(DSLParser.ContractContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#contractBody}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitContractBody(DSLParser.ContractBodyContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#parties}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitParties(DSLParser.PartiesContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#partyDeclaration}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPartyDeclaration(DSLParser.PartyDeclarationContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#terms}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTerms(DSLParser.TermsContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#termDeclaration}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitTermDeclaration(DSLParser.TermDeclarationContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#conditions}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConditions(DSLParser.ConditionsContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#conditionDeclaration}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConditionDeclaration(DSLParser.ConditionDeclarationContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#penalties}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPenalties(DSLParser.PenaltiesContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#penaltyDeclaration}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPenaltyDeclaration(DSLParser.PenaltyDeclarationContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#disputeResolution}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDisputeResolution(DSLParser.DisputeResolutionContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#disputeDeclaration}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDisputeDeclaration(DSLParser.DisputeDeclarationContext ctx);
	/**
	 * Visit a parse tree produced by {@link DSLParser#value}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitValue(DSLParser.ValueContext ctx);
}