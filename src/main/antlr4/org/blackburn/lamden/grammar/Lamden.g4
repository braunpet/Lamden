grammar Lamden;

file : statement* EOF;

statement : copystmt+;

copystmt : lefthds EQ righthds NL;

lefthds: leftattributchain;

leftattributchain: leftattribut+;

righthds: righthdsfunction | rightattributchain | literalvalue;

literalvalue: textliteral | numberliteral | collectionliteral;

textliteral: TEXT;

numberliteral:  NUMBER;

collectionliteral: ARR_LEFT literalvalue (COMMA literalvalue)* ARR_RIGHT;

rightattributchain: rightattribut+;

righthdsfunction : functionName FUNCTION_LEFT righthds (COMMA righthds )* FUNCTION_RIGHT;

functionName : IDENTIFIER;

leftattribut: attrname leftattrarray?;

rightattribut: attrname rightattrarray?;

attrname: ATTRIBUT;

leftattrarray: ARR_LEFT leftarraytype ARR_RIGHT;

leftarraytype: PLUS | EQ | range;

range: ( NUMBER | rangeleftid | ATSYMBOL ) COLON rangerightid?;

rangeleftid: IDENTIFIER;

rangerightid: IDENTIFIER;

rightattrarray: ARR_LEFT rightarraytype ARR_RIGHT;

rightarraytype: filterExpr | STAR | LAST;

//filterExpr: functionName ( FUNCTION_LEFT attrname+ FUNCTION_RIGHT )?;

filterExpr: operand comparisonOp operand;

operand :   NUMBER |   TEXT |   variable ;

variable :   ATTRIBUT ;

comparisonOp
    :   '=='
    |   '!='
    |   '<'
    |   '<='
    |   '>'
    |   '>='
    ;

COLON: ':';

ATSYMBOL: '@';

COMMA: ',';

STAR: '*';

LAST : '!';

PLUS: '+';

EQ: '=' ;

ARR_LEFT: '[';

ARR_RIGHT: ']';

FUNCTION_LEFT: '(';

FUNCTION_RIGHT: ')';

IMPORT: 'import' ;

PACKAGE : 'package' ;

SOURCE: 'source';

TARGET: 'target';

CLASS: 'class';

IDENTIFIER: [a-zA-Z] [a-zA-Z0-9]* ;

FULL_CLASSNAME : IDENTIFIER ( '.' IDENTIFIER )* ('.*')?;

ATTRIBUT: '.' ('_')? ('a' .. 'z' ) (('a' .. 'z' ) | ('A' .. 'Z' ) | ('0' .. '9'))* ;

NUMBER : ('0' .. '9') + ('.' ('0' .. '9') +)? ;

TEXT: '"' (~["\\] | '\\' .)* '"';

LINE_COMMENT : '//' ~[\r\n]* -> skip ;

NL: ';';

WHITESPACE : [ \r\n\t] + -> skip;
