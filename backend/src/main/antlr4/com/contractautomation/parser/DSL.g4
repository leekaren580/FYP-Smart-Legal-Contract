grammar DSL;

// Parser Rules
contract: 'contract' IDENTIFIER '{' contractBody '}' EOF;

contractBody: (parties | terms | conditions | penalties | disputeResolution)*;

parties: 'parties' '{' partyDeclaration* '}';
partyDeclaration: IDENTIFIER ':' value;

terms: 'terms' '{' termDeclaration* '}';
termDeclaration: IDENTIFIER ':' value;

conditions: 'conditions' '{' conditionDeclaration* '}';
conditionDeclaration: IDENTIFIER ':' value;

penalties: 'penalties' '{' penaltyDeclaration* '}';
penaltyDeclaration: IDENTIFIER ':' value;

disputeResolution: 'dispute_resolution' '{' disputeDeclaration* '}';
disputeDeclaration: IDENTIFIER ':' value;

value: STRING
     | NUMBER
     | ADDRESS
     | BOOLEAN
     | IDENTIFIER
     ;

// Lexer Rules
IDENTIFIER: [a-zA-Z_][a-zA-Z0-9_]*;
STRING: '"' (~["\r\n])* '"';
NUMBER: [0-9]+ ('.' [0-9]+)?;
ADDRESS: '0x' [a-fA-F0-9]+;
BOOLEAN: 'true' | 'false';

// Whitespace and Comments
WS: [ \t\r\n]+ -> skip;
COMMENT: '//' ~[\r\n]* -> skip;
BLOCK_COMMENT: '/*' .*? '*/' -> skip;