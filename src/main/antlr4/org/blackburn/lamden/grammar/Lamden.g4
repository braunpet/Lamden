grammar Lamden;

// Parser rules

file
    : NL* (assignment (NL+ assignment)*)? NL* EOF
    ;

assignment
    : targetPath ASSIGN expr
    ;

targetPath
    : step+
    ;

step
    : DOT IDENT LBRACK STAR RBRACK        # CollStep
    | DOT IDENT LBRACK QMARK filterExpr RBRACK  # FilteredStep
    | DOT IDENT                            # EdgeStep
    ;

expr
    : left=expr PLUS right=expr                             # ConcatExpr
    | left=expr JOIN LBRACK key=IDENT RBRACK right=expr    # JoinKeyExpr
    | left=expr JOIN right=expr                             # JoinExpr
    | name=IDENT LPAREN argList? RPAREN                    # FuncExpr
    | step+                                                 # PathExpr
    | literal                                               # LitExpr
    ;

argList
    : expr (COMMA expr)*
    ;

filterExpr
    : IDENT compOp scalar
    ;

compOp
    : EQ | NEQ | LTE | GTE | LT | GT
    ;

scalar
    : STRING | NUMBER | BOOL
    ;

literal
    : STRING | NUMBER | BOOL
    ;

// Lexer rules

ASSIGN : '=' ;
EQ     : '==' ;
NEQ    : '!=' ;
LTE    : '<=' ;
GTE    : '>=' ;
LT     : '<' ;
GT     : '>' ;
PLUS   : '+' ;
JOIN   : 'join' ;
BOOL   : 'true' | 'false' ;
LBRACK : '[' ;
RBRACK : ']' ;
LPAREN : '(' ;
RPAREN : ')' ;
COMMA  : ',' ;
QMARK  : '?' ;
DOT    : '.' ;
STAR   : '*' ;

IDENT  : [a-zA-Z_][a-zA-Z0-9_]* ;
NUMBER : '-'? [0-9]+ ('.' [0-9]+)? ;
STRING : '"' (~["\\\r\n] | '\\' .)* '"' ;

LINE_COMMENT : '#' ~[\r\n]* -> skip ;
NL           : [\r\n]+ ;
WS           : [ \t]+ -> skip ;
