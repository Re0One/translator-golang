package CourseWork;

public class SyntaxL {
    private final Lexer lex;
    private final SemanticAnalyzer sem = new SemanticAnalyzer();
    private int index;
    private String currentId = null;

    public SyntaxL(Lexer lex) {
        this.lex = lex;
        this.index = 0;
    }

    public SemanticAnalyzer getSemanticAnalyzer() {
        return sem;
    }

    public Token getTok() {
        if (index < lex.getTokens().size()) {
            return lex.getTokens().get(index);
        }
        return new Token(TokenType.EOF, "EOF", 0, 0, null);
    }

    private void next() {
        index++;
    }

    private boolean isStartOfOper(TokenType t) {
        return t == TokenType.KEYWORD_VAR
                || t == TokenType.LBRACE
                || t == TokenType.KEYWORD_FOR
                || t == TokenType.IDENTIFIER;
    }

    public static String errorMessage(int kod, Token actual) {
        String met = (actual.getType() == TokenType.EOF || actual.getType() == TokenType.DOLLAR)
                ? "конец файла (EOF)"
                : "'" + actual.getValue() + "' (" + actual.getType() + ")";
        String expected;

        switch (kod) {
            case 1:  expected = "ключевое слово 'func'"; break;
            case 2:  expected = "ключевое слово 'main'"; break;
            case 3:  expected = "открывающая круглая скобка '('"; break;
            case 4:  expected = "закрывающая круглая скобка ')'"; break;
            case 5:  expected = "открывающая фигурная скобка '{'"; break;
            case 6:  expected = "закрывающая фигурная скобка '}'"; break;
            case 7:  expected = "маркер конца программы '$'"; break;
            case 8:  expected = "оператор ('var', '{', 'for' или идентификатор)"; break;
            case 9:  expected = "'++', '--', '=', ':=' или ',' после идентификатора"; break;
            case 10: expected = "'=' или ':=' после списка идентификаторов"; break;
            case 11: expected = "идентификатор после ','"; break;
            case 12: expected = "ключевое слово 'var'"; break;
            case 13: expected = "тип 'int' или оператор присваивания ('=', ':=')"; break;
            case 14: expected = "оператор присваивания ('=' или ':=')"; break;
            case 15: expected = "идентификатор (имя переменной)"; break;
            case 16: expected = "оператор присваивания ('=' или ':=') в инициализации"; break;
            case 17: expected = "ключевое слово 'for'"; break;
            case 18: expected = "точка с запятой ';' после блока инициализации цикла"; break;
            case 19: expected = "инкремент '++' или декремент '--'"; break;
            case 20: expected = "операнд (идентификатор или число)"; break;
            case 21: expected = "знак сравнения ('>=', '>', '<=', '<', '==', '!=')"; break;
            case 22: expected = "операнд (идентификатор, число) или '(' в выражении"; break;
            case 23: expected = "закрывающая круглая скобка ')'"; break;
            case 24: expected = "разделитель '#' или '}' после оператора"; break;
            case 25: expected = "идентификатор или ';' в блоке инициализации цикла"; break;
            case 26: expected = "';' или начало тела цикла ('var', '{', 'for', идентификатор)"; break;
            case 27: expected = "конец файла (обнаружены лишние токены после '$')"; break;
            default: expected = "неизвестная синтаксическая конструкция"; break;
        }

        return String.format("Ожидалось %s, а встретился %s (строка %d, позиция %d)",
                expected, met, actual.getLine(), actual.getColumn());
    }

    // <прог> ::= func main() { <спис_опер> } $
    public int prog() {
        if (getTok().getType() != TokenType.KEYWORD_FUNC) return 1;
        next();

        if (getTok().getType() != TokenType.KEYWORD_MAIN) return 2;
        sem.d1_programStart("main");
        next();

        if (getTok().getType() != TokenType.LPAR) return 3;
        next();

        if (getTok().getType() != TokenType.RPAR) return 4;
        next();

        if (getTok().getType() != TokenType.LBRACE) return 5;
        next();

        int kod = spisOper();
        if (kod != -1) return kod;

        if (getTok().getType() != TokenType.RBRACE) return 6;
        next();

        if (getTok().getType() != TokenType.DOLLAR) return 7;
        next();

        if (getTok().getType() != TokenType.EOF) return 27;

        return -1;
    }

    // <спис_опер> ::= <опер> <A>
    private int spisOper() {
        int kod = oper();
        if (kod != -1) return kod;
        return ruleA();
    }

    // <A> ::= # <опер> <A> | ε
    private int ruleA() {
        TokenType t = getTok().getType();
        if (t == TokenType.HASH) {
            next();
            int kod = oper();
            if (kod != -1) return kod;
            return ruleA();
        }
        if (t == TokenType.RBRACE) {
            return -1;
        }
        return 24;
    }

    // <опер> ::= <опис> | <составной> | <цикл> | id <Q>
    private int oper() {
        TokenType t = getTok().getType();
        if (t == TokenType.KEYWORD_VAR) return opis();
        if (t == TokenType.LBRACE)      return sostavnoi();
        if (t == TokenType.KEYWORD_FOR) return cycle();
        if (t == TokenType.IDENTIFIER) {
            currentId = getTok().getValue();
            next();
            return ruleQ();
        }
        return 8;
    }

    // <Q> ::= ++ | -- | <eq> <спис_выраж> | , id <Q1>
    private int ruleQ() {
        TokenType t = getTok().getType();
        if (t == TokenType.INC || t == TokenType.DEC) {
            sem.checkIncrement(currentId);
            next();
            return -1;
        }
        if (t == TokenType.ASSIGN || t == TokenType.ASSIGN_SHORT) {
            boolean isShort = (t == TokenType.ASSIGN_SHORT);
            String target = currentId;
            int kod = eq();
            if (kod != -1) return kod;
            kod = spisVyrazh();
            if (kod != -1) return kod;

            if (isShort) {
                sem.ensureDeclaredForShortAssign(target);
            }
            sem.setCurrentTarget(target);
            sem.d10_checkTypeAndConvert(target);
            sem.d10_saveValueToVar(target);
            return -1;
        }
        if (t == TokenType.COMMA) {
            next();
            if (getTok().getType() != TokenType.IDENTIFIER) return 11;
            sem.d4_pushVar(currentId);
            sem.d4_pushVar(getTok().getValue());
            next();
            return ruleQ1();
        }
        return 9;
    }

    // <Q1> ::= <eq> <спис_выраж> | , id <Q1>
    private int ruleQ1() {
        TokenType t = getTok().getType();
        if (t == TokenType.ASSIGN || t == TokenType.ASSIGN_SHORT) {
            boolean isShort = (t == TokenType.ASSIGN_SHORT);
            int kod = eq();
            if (kod != -1) return kod;
            kod = spisVyrazh();
            if (kod != -1) return kod;
            if (isShort) {
                sem.d5_saveType("int");
                sem.d2_moveStackToTable();
            }
            return -1;
        }
        if (t == TokenType.COMMA) {
            next();
            if (getTok().getType() != TokenType.IDENTIFIER) return 11;
            sem.d4_pushVar(getTok().getValue());
            next();
            return ruleQ1();
        }
        return 10;
    }

    // <составной> ::= { <спис_опер> }
    private int sostavnoi() {
        if (getTok().getType() != TokenType.LBRACE) return 5;
        next();

        int kod = spisOper();
        if (kod != -1) return kod;

        if (getTok().getType() != TokenType.RBRACE) return 6;
        next();

        return -1;
    }

    // <опис> ::= var <спис_перем> <D>
    private int opis() {
        if (getTok().getType() != TokenType.KEYWORD_VAR) return 12;
        next();

        int kod = spisPerem();
        if (kod != -1) return kod;

        kod = ruleD();
        if (kod != -1) return kod;

        sem.d2_moveStackToTable();
        return -1;
    }

    // <D> ::= int <E> | <eq> <спис_выраж>
    private int ruleD() {
        TokenType t = getTok().getType();
        if (t == TokenType.KEYWORD_INT) {
            sem.d5_saveType("int");
            next();
            return ruleE();
        }
        if (t == TokenType.ASSIGN || t == TokenType.ASSIGN_SHORT) {
            sem.d5_saveType("int");
            int kod = eq();
            if (kod != -1) return kod;
            return spisVyrazh();
        }
        return 13;
    }

    // <E> ::= <eq> <спис_выраж> | ε
    private int ruleE() {
        TokenType t = getTok().getType();
        if (t == TokenType.ASSIGN || t == TokenType.ASSIGN_SHORT) {
            int kod = eq();
            if (kod != -1) return kod;
            return spisVyrazh();
        }
        if (t == TokenType.HASH || t == TokenType.RBRACE) {
            return -1;
        }
        return 24;
    }

    // <eq> ::= = | :=
    private int eq() {
        TokenType t = getTok().getType();
        if (t == TokenType.ASSIGN || t == TokenType.ASSIGN_SHORT) {
            next();
            return -1;
        }
        return 14;
    }

    // <спис_перем> ::= id <B>
    private int spisPerem() {
        if (getTok().getType() != TokenType.IDENTIFIER) return 15;
        sem.d4_pushVar(getTok().getValue());
        next();
        return ruleB();
    }

    // <B> ::= , id <B> | ε
    private int ruleB() {
        TokenType t = getTok().getType();
        if (t == TokenType.COMMA) {
            next();
            if (getTok().getType() != TokenType.IDENTIFIER) return 11;
            sem.d4_pushVar(getTok().getValue());
            next();
            return ruleB();
        }
        if (t == TokenType.KEYWORD_INT || t == TokenType.ASSIGN || t == TokenType.ASSIGN_SHORT) {
            return -1;
        }
        return 13;
    }

    // <спис_выраж> ::= <выраж> <C>
    private int spisVyrazh() {
        int kod = vyrazh();
        if (kod != -1) return kod;
        return ruleC();
    }

    // <C> ::= , <выраж> <C> | ε
    private int ruleC() {
        TokenType t = getTok().getType();
        if (t == TokenType.COMMA) {
            next();
            int kod = vyrazh();
            if (kod != -1) return kod;
            return ruleC();
        }
        if (t == TokenType.HASH || t == TokenType.SEMICOLON || t == TokenType.RPAR || t == TokenType.RBRACE) {
            return -1;
        }
        return 24;
    }

    // <н_присв> ::= id <R>
    private int nPrisv() {
        if (getTok().getType() != TokenType.IDENTIFIER) return 15;
        currentId = getTok().getValue();
        next();
        return ruleR();
    }

    // <R> ::= <eq> <спис_выраж> | , id <R>
    private int ruleR() {
        TokenType t = getTok().getType();
        if (t == TokenType.ASSIGN || t == TokenType.ASSIGN_SHORT) {
            boolean isShort = (t == TokenType.ASSIGN_SHORT);
            String target = currentId;
            int kod = eq();
            if (kod != -1) return kod;
            kod = spisVyrazh();
            if (kod != -1) return kod;

            if (isShort) {
                sem.ensureDeclaredForShortAssign(target);
            }
            sem.setCurrentTarget(target);
            sem.d10_checkTypeAndConvert(target);
            sem.d10_saveValueToVar(target);
            return -1;
        }
        if (t == TokenType.COMMA) {
            next();
            if (getTok().getType() != TokenType.IDENTIFIER) return 11;
            currentId = getTok().getValue();
            next();
            return ruleR();
        }
        return 16;
    }

    // <цикл> ::= for <блок_иниц> <условие> <блок_шага> <опер>
    private int cycle() {
        if (getTok().getType() != TokenType.KEYWORD_FOR) return 17;
        next();

        int kod = blokInic();
        if (kod != -1) return kod;

        kod = uslovie();
        if (kod != -1) return kod;

        kod = blokShaga();
        if (kod != -1) return kod;

        return oper();
    }

    // <блок_иниц> ::= <н_присв> ; | ;
    private int blokInic() {
        TokenType t = getTok().getType();
        if (t == TokenType.IDENTIFIER) {
            int kod = nPrisv();
            if (kod != -1) return kod;
            if (getTok().getType() != TokenType.SEMICOLON) return 18;
            next();
            return -1;
        }
        if (t == TokenType.SEMICOLON) {
            next();
            return -1;
        }
        return 25;
    }

    // <блок_шага> ::= ; <шаг> | ε
    private int blokShaga() {
        TokenType t = getTok().getType();
        if (t == TokenType.SEMICOLON) {
            next();
            return shag();
        }
        if (isStartOfOper(t)) {
            return -1;
        }
        return 26;
    }

    // <шаг> ::= id <шаг1>
    private int shag() {
        if (getTok().getType() != TokenType.IDENTIFIER) return 15;
        sem.checkIncrement(getTok().getValue());
        next();
        return shag1();
    }

    // <шаг1> ::= ++ | --
    private int shag1() {
        TokenType t = getTok().getType();
        if (t == TokenType.INC || t == TokenType.DEC) {
            next();
            return -1;
        }
        return 19;
    }

    // <условие> ::= <операнд> <знак_сравн> <операнд>
    private int uslovie() {
        int kod = operand();
        if (kod != -1) return kod;

        kod = znakSravn();
        if (kod != -1) return kod;

        return operand();
    }

    // <операнд> ::= id | lit
    private int operand() {
        Token tok = getTok();
        if (tok.getType() == TokenType.IDENTIFIER) {
            sem.d15_saveValue(tok.getValue());
            next();
            return -1;
        }
        if (tok.getType() == TokenType.NUMBER_LITERAL) {
            sem.d6_saveLiteralInitial(tok.getValue());
            next();
            return -1;
        }
        return 20;
    }

    // <знак_сравн> ::= >= | > | <= | < | == | !=
    private int znakSravn() {
        TokenType t = getTok().getType();
        if (t == TokenType.GREATER_EQUAL || t == TokenType.GREATER
                || t == TokenType.LESS_EQUAL || t == TokenType.LESS
                || t == TokenType.EQUAL_EQUAL || t == TokenType.NOT_EQUAL) {
            next();
            return -1;
        }
        return 21;
    }

    // <выраж> ::= <терм> <Y>
    private int vyrazh() {
        int kod = term();
        if (kod != -1) return kod;
        return ruleY();
    }

    // <Y> ::= + <терм> <Y> | - <терм> <Y> | ε
    private int ruleY() {
        TokenType t = getTok().getType();
        if (t == TokenType.PLUS || t == TokenType.MINUS) {
            next();
            int kod = term();
            if (kod != -1) return kod;
            return ruleY();
        }
        if (t == TokenType.HASH || t == TokenType.SEMICOLON || t == TokenType.COMMA
                || t == TokenType.RPAR || t == TokenType.RBRACE) {
            return -1;
        }
        return 24;
    }

    // <терм> ::= <множ> <Z>
    private int term() {
        int kod = mnozh();
        if (kod != -1) return kod;
        return ruleZ();
    }

    // <Z> ::= * <множ> <Z> | / <множ> <Z> | ε
    private int ruleZ() {
        TokenType t = getTok().getType();
        if (t == TokenType.STAR || t == TokenType.SLASH) {
            next();
            int kod = mnozh();
            if (kod != -1) return kod;
            return ruleZ();
        }
        if (t == TokenType.PLUS || t == TokenType.MINUS || t == TokenType.HASH
                || t == TokenType.SEMICOLON || t == TokenType.COMMA
                || t == TokenType.RPAR || t == TokenType.RBRACE) {
            return -1;
        }
        return 24;
    }

    // <множ> ::= <операнд> | ( <выраж> )
    private int mnozh() {
        TokenType t = getTok().getType();
        if (t == TokenType.IDENTIFIER || t == TokenType.NUMBER_LITERAL) {
            return operand();
        }
        if (t == TokenType.LPAR) {
            next();
            int kod = vyrazh();
            if (kod != -1) return kod;
            if (getTok().getType() != TokenType.RPAR) return 23;
            next();
            return -1;
        }
        return 22;
    }
}