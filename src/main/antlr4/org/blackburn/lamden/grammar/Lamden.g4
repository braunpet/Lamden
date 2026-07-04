grammar Lamden;

// Parser rules

file
    : NL* (statement (NL+ statement)*)? NL* EOF
    ;

statement
    : assignment    # AssignmentStmt
    | collBlock     # CollBlockStmt
    ;

assignment
    : targetPath ASSIGN expr
    ;

// Block-Syntax: .target[*] from <blockSource> [as alias] [groupBy ...] [sortBy ...] { ... }
// Mehrere Blöcke mit gleichem Ziel-Collection-Namen werden angehängt (implizites Concat).
// Der optionale Alias bindet das aktuelle Source-Element für Blockkörper und verschachtelte Blöcke.
// groupBy/sortBy wirken auf den bereits aufgelösten (und gefilterten) flachen Elementstrom der
// blockSource — unabhängig davon, ob diese eine einfache Collection, ein Join/Concat oder ein
// flatMap ist; siehe TransformEngine für die genaue Auswertungsreihenfolge.
collBlock
    : blockHead FROM blockSource (AS alias=IDENT)? groupByClause? sortByClause? NL* LBRACE NL*
      (statement (NL+ statement)*)?
      NL* RBRACE
    ;

// `groupBy <key-expr> as <groupAlias>`: der Group-Alias ist in dieser ersten Version verpflichtend.
groupByClause
    : GROUPBY keyExpr=expr AS groupAlias=IDENT
    ;

// `sortBy <key1> [asc|desc], <key2> [asc|desc], ...`
sortByClause
    : SORTBY sortKey (COMMA sortKey)*
    ;

sortKey
    : expr direction=(ASC | DESC)?
    ;

// Quelle eines Collection-Blocks: einfach, joined, konkateniert oder verschachtelt (flatMap).
// Eine flatMap-Kette (mehr als ein flatMap im selben Block-Header) wird bewusst nicht unterstützt:
// die Grammatik erlaubt nur genau einen flatMap-Schritt, ein weiteres "flatMap" an dieser Stelle
// ist ein Syntaxfehler.
blockSource
    : left=blockSource PLUS right=blockHead                              # ConcatBlockSource
    | left=blockHead JOIN LBRACK key=IDENT RBRACK right=blockHead       # JoinKeyBlockSource
    | left=blockHead JOIN right=blockHead                                # JoinBlockSource
    | outer=blockHead (AS outerAlias=IDENT)? FLATMAP inner=blockHead (AS innerAlias=IDENT)?  # FlatMapBlockSource
    | blockHead                                                          # SingleBlockSource
    ;

// Kopf eines Collection-Blocks (nur Collection-Steps, keine Edge-Steps)
blockHead
    : DOT IDENT LBRACK STAR RBRACK                          # PlainBlockHead
    | DOT IDENT LBRACK QMARK filterExpr RBRACK              # FilteredBlockHead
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
    | ROOT LPAREN RPAREN step*                              # RootExpr
    | PARENT LPAREN RPAREN step*                            # ParentExpr
    | alias=IDENT step+                                     # AliasExpr
    | step+                                                 # PathExpr
    | literal                                               # LitExpr
    ;

argList
    : expr (COMMA expr)*
    ;

filterExpr
    : IDENT compOp scalar                     # CompareFilterExpr
    | BANG IDENT                              # NotExistsFilterExpr
    | IDENT LPAREN filterCallArgs? RPAREN     # PredicateFilterExpr
    | IDENT                                   # ExistsFilterExpr
    ;

filterCallArgs : filterCallArg (COMMA filterCallArg)* ;

filterCallArg
    : DOT IDENT (DOT IDENT)*            # PathFilterArg
    | ROOT LPAREN RPAREN (DOT IDENT)*   # RootFilterArg
    | PARENT LPAREN RPAREN (DOT IDENT)* # ParentFilterArg
    | alias=IDENT (DOT IDENT)+           # AliasFilterArg
    | scalar                             # ScalarFilterArg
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
BANG   : '!' ;
EQ     : '==' ;
NEQ    : '!=' ;
LTE    : '<=' ;
GTE    : '>=' ;
LT     : '<' ;
GT     : '>' ;
PLUS   : '+' ;
LBRACE : '{' ;
RBRACE : '}' ;
JOIN    : 'join' ;
FROM    : 'from' ;
AS      : 'as' ;
ROOT    : 'root' ;
PARENT  : 'parent' ;
FLATMAP : 'flatMap' ;
GROUPBY : 'groupBy' ;
SORTBY  : 'sortBy' ;
ASC     : 'asc' ;
DESC    : 'desc' ;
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
