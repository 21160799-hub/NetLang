// NetLang.g4 -- especificacion formal de la gramatica (ANTLR4). Equivale a G1-G33 del documento.
// Nota: es la referencia formal. El compilador del proyecto usa un analizador descendente recursivo
// escrito a mano con la misma estructura (un metodo por produccion).
grammar NetLang;

programa      : elementoGlobal* EOF ;
elementoGlobal: declVar | declVlan | declSwitch | declFunc ;
declVar       : tipo ID ('=' expr)? ';' ;
tipo          : 'int' | 'string' | 'bool' | 'ip' | 'list' ;
declVlan      : 'vlan' ID 'id' expr 'name' expr ';' ;
declSwitch    : 'switch' ID '{' (declVar | sentencia)* '}' ;
declFunc      : 'func' tipo ID '(' params? ')' '{' (declVar | sentencia)* '}' ;
params        : param (',' param)* ;
param         : tipo ID ;

sentencia     : asignacion | sentPort | sentAddress | sentIf | sentWhile | sentWarn | sentShow | sentReturn ;
asignacion    : ID '=' expr ';' ;
sentPort      : 'port' expr 'access' ID ';'
              | 'port' expr 'trunk' 'allow' expr ';' ;
sentAddress   : 'address' ID direccion '/' INT ';' ;
direccion     : IPLIT | ID ;
sentIf        : 'if' '(' expr ')' bloque ('else' bloque)? ;
sentWhile     : 'while' '(' expr ')' bloque ;
sentWarn      : 'warn' expr ';' ;
sentShow      : 'show' expr ';' ;
sentReturn    : 'return' expr ';' ;
bloque        : '{' sentencia* '}' ;

expr          : exprOr ;
exprOr        : exprAnd ('||' exprAnd)* ;
exprAnd       : exprEq ('&&' exprEq)* ;
exprEq        : exprRel (('==' | '!=') exprRel)* ;
exprRel       : exprAdd (('<' | '<=' | '>' | '>=') exprAdd)? ;
exprAdd       : exprMul (('+' | '-') exprMul)* ;
exprMul       : exprUn (('*' | '/') exprUn)* ;
exprUn        : ('!' | '-') exprUn | primario ;
primario      : INT | STRING | 'true' | 'false' | IPLIT
              | ID '(' (expr (',' expr)*)? ')'          // llamada (G31)
              | ID '.' ('id' | 'name')                  // campo de VLAN (G32)
              | 'string' '(' expr ')'                   // conversion explicita (G33)
              | ID | listaLit | '(' expr ')' ;
listaLit      : '[' ID (',' ID)* ']' ;

IPLIT   : [0-9]+ '.' [0-9]+ '.' [0-9]+ '.' [0-9]+ ;
INT     : [0-9]+ ;
STRING  : '"' ~["\r\n]* '"' ;
ID      : [A-Za-z_][A-Za-z0-9_]* ;
LINE_COMMENT  : '//' ~[\r\n]* -> skip ;
BLOCK_COMMENT : '/*' .*? '*/' -> skip ;
WS      : [ \t\r\n]+ -> skip ;
