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

righthdsfunction : functionName FUNCTION_LEFT rightattributchain (COMMA rightattributchain )* FUNCTION_RIGHT;

functionName : IDENTIFIER;

leftattribut: attrname leftattrarray?;

rightattribut: attrname rightattrarray?;

attrname: ATTRIBUT;

leftattrarray: ARR_LEFT leftarraytype ARR_RIGHT;

leftarraytype: PLUS | EQ;

rightattrarray: ARR_LEFT rightarraytype ARR_RIGHT;

rightarraytype: filterExpr | STAR | LAST;

filterExpr: functionName ( FUNCTION_LEFT attrname+ FUNCTION_RIGHT )?;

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

ATTRIBUT: '.' ('a' .. 'z' ) (('a' .. 'z' ) | ('A' .. 'Z' ) | ('0' .. '9'))* ;

NUMBER : ('0' .. '9') + ('.' ('0' .. '9') +)? ;

TEXT: '"' (~["\\] | '\\' .)* '"';

LINE_COMMENT : '//' ~[\r\n]* -> skip ;

NL: ';';

WHITESPACE : [ \r\n\t] + -> skip;

/*equation
   : expression relop expression
   ;

expression
   :  expression  POW expression
   |  expression  (TIMES | DIV)  expression
   |  expression  (PLUS | MINUS) expression
   |  LPAREN expression RPAREN
   |  (PLUS | MINUS)* atom
   ;

atom
   : scientific
   | variable
   ;

scientific
   : SCIENTIFIC_NUMBER
   ;

variable
   : VARIABLE
   ;

relop
   : EQ
   | GT
   | LT
   ;


VARIABLE
   : VALID_ID_START VALID_ID_CHAR*
   ;


fragment VALID_ID_START
   : ('a' .. 'z') | ('A' .. 'Z') | '_'
   ;


fragment VALID_ID_CHAR
   : VALID_ID_START | ('0' .. '9')
   ;

//The NUMBER part gets its potential sign from "(PLUS | MINUS)* atom" in the expression rule
SCIENTIFIC_NUMBER
   : NUMBER (E SIGN? UNSIGNED_INTEGER)?
   ;

fragment NUMBER
   : ('0' .. '9') + ('.' ('0' .. '9') +)?
   ;

fragment UNSIGNED_INTEGER
   : ('0' .. '9')+
   ;


fragment E
   : 'E' | 'e'
   ;


fragment SIGN
   : ('+' | '-')
   ;


LPAREN
   : '('
   ;


RPAREN
   : ')'
   ;


PLUS
   : '+'
   ;


MINUS
   : '-'
   ;


TIMES
   : '*'
   ;


DIV
   : '/'
   ;


GT
   : '>'
   ;


LT
   : '<'
   ;


EQ
   : '='
   ;


POINT
   : '.'
   ;


POW
   : '^'
   ;


WS
   : [ \r\n\t] + -> skip
   ;
*/
