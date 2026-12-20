package CourseWork;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class SyntaxLR {
    private final List<Token> tokens = new ArrayList<>();
    private final Deque<Integer> sost = new ArrayDeque<>();
    private final Deque<TokenType> razb = new ArrayDeque<>();
    private final Deque<String> valStack = new ArrayDeque<>();
    private final SemanticAnalyzer sem = new SemanticAnalyzer();

    private int index = 0;
    private int errKod = -1;

    public SyntaxLR(Lexer lex) {
        for (Token t : lex.getTokens()) {
            if (t.getType() == TokenType.EOF) {
                break;
            }
            tokens.add(t);
        }
    }

    public SemanticAnalyzer getSemanticAnalyzer() {
        return sem;
    }

    private TokenType cur() {
        return index < tokens.size() ? tokens.get(index).getType() : TokenType.DOLLAR;
    }

    private TokenType peek(int offset) {
        int i = index + offset;
        return i < tokens.size() ? tokens.get(i).getType() : TokenType.DOLLAR;
    }

    public Token getTok() {
        return index < tokens.size()
                ? tokens.get(index)
                : new Token(TokenType.DOLLAR, "$", 0, 0, null);
    }

    private void sdvig(int newState) {
        Token tok = getTok();
        razb.push(tok.getType());
        valStack.push(tok.getValue());
        index++;
        sost.push(newState);
    }

    private void perex(int nom) {
        sost.push(nom);
    }

    private boolean priv(int kol, TokenType net) {
        String[] vals = new String[kol];
        TokenType[] types = new TokenType[kol];

        for (int i = kol - 1; i >= 0; i--) {
            types[i] = razb.pop();
            vals[i] = valStack.pop();
            sost.pop();
        }

        String resultVal = applySemantics(net, kol, types, vals);

        razb.push(net);
        valStack.push(resultVal);

        int state = sost.peek();
        int next = gotoTable(state, net);
        if (next < 0) {
            errKod = state;
            return false;
        }
        perex(next);
        return true;
    }

    private String applySemantics(TokenType net, int kol, TokenType[] types, String[] vals) {
        switch (net) {
            case N_PROG:
                sem.d1_programStart("main");
                return "main";

            case N_OPERAND:
                if (types[0] == TokenType.IDENTIFIER) {
                    sem.d15_saveValue(vals[0]);
                } else if (types[0] == TokenType.NUMBER_LITERAL) {
                    sem.d6_saveLiteralInitial(vals[0]);
                }
                return vals[0];

            case N_SPIS_PEREM:
                if (kol == 1) {
                    return vals[0];
                }
                return vals[0] + "," + vals[2];

            case N_SPIS_VYRAZH:
                if (kol == 1) {
                    return vals[0];
                }
                return vals[0] + "," + vals[2];

            case N_VYRAZH:
            case N_TERM:
                if (kol == 3) {
                    return vals[0] + " " + vals[1] + " " + vals[2];
                }
                return vals[0];

            case N_MNOZH:
                if (kol == 3) {
                    return "(" + vals[1] + ")";
                }
                return vals[0];

            case N_EQ:
                return vals[0];

            case N_OPIS: {
                // var <спис_перем> int                          (kol == 3)
                // var <спис_перем> <eq> <спис_выраж>            (kol == 4)
                // var <спис_перем> int <eq> <спис_выраж>        (kol == 5)
                String[] vars = vals[1].split(",");
                sem.d5_saveType("int");
                for (String v : vars) {
                    sem.d4_pushVar(v.trim());
                }
                sem.d2_moveStackToTable();

                if (kol == 4 || kol == 5) {
                    String[] exprs = vals[kol - 1].split(",");
                    for (int i = 0; i < vars.length; i++) {
                        String varName = vars[i].trim();
                        String exprVal = i < exprs.length ? exprs[i].trim() : exprs[exprs.length - 1].trim();
                        sem.d15_saveValue(exprVal);
                        sem.d10_checkTypeAndConvert(varName);
                        sem.d10_saveValueToVar(varName);
                    }
                }
                return "";
            }

            case N_N_PRISV: {
                // <спис_перем> (= | :=) <спис_выраж>
                String[] vars = vals[0].split(",");
                boolean isShort = ":=".equals(vals[1]);
                String[] exprs = vals[2].split(",");

                for (int i = 0; i < vars.length; i++) {
                    String varName = vars[i].trim();
                    String exprVal = i < exprs.length ? exprs[i].trim() : exprs[exprs.length - 1].trim();
                    if (isShort) {
                        sem.ensureDeclaredForShortAssign(varName);
                    }
                    sem.d15_saveValue(exprVal);
                    sem.setCurrentTarget(varName);
                    sem.d10_checkTypeAndConvert(varName);
                    sem.d10_saveValueToVar(varName);
                }
                return "";
            }

            case N_SHAG:
                sem.checkIncrement(vals[0]);
                return vals[0];

            default:
                return kol > 0 ? vals[0] : "";
        }
    }

    private int gotoTable(int state, TokenType nt) {
        switch (state) {
            case 0:
                if (nt == TokenType.N_PROG) return 29;
                break;
            case 4:
                if (nt == TokenType.N_SPIS_OPER) return 5;
                if (nt == TokenType.N_OPER) return 6;
                if (nt == TokenType.N_OPIS) return 7;
                if (nt == TokenType.N_SOSTAVNOI) return 8;
                if (nt == TokenType.N_SHAG) return 9;
                if (nt == TokenType.N_N_PRISV) return 10;
                if (nt == TokenType.N_CIKL) return 11;
                if (nt == TokenType.N_SPIS_PEREM) return 15;
                break;
            case 13:
                if (nt == TokenType.N_SPIS_OPER) return 21;
                if (nt == TokenType.N_OPER) return 6;
                if (nt == TokenType.N_OPIS) return 7;
                if (nt == TokenType.N_SOSTAVNOI) return 8;
                if (nt == TokenType.N_SHAG) return 9;
                if (nt == TokenType.N_N_PRISV) return 10;
                if (nt == TokenType.N_CIKL) return 11;
                if (nt == TokenType.N_SPIS_PEREM) return 15;
                break;
            case 12:
                if (nt == TokenType.N_SPIS_PEREM) return 19;
                break;
            case 16:
                if (nt == TokenType.N_BLOK_INIC) return 27;
                if (nt == TokenType.N_N_PRISV) return 28;
                if (nt == TokenType.N_SPIS_PEREM) return 15;
                break;
            case 18:
                if (nt == TokenType.N_OPER) return 31;
                if (nt == TokenType.N_OPIS) return 7;
                if (nt == TokenType.N_SOSTAVNOI) return 8;
                if (nt == TokenType.N_SHAG) return 9;
                if (nt == TokenType.N_N_PRISV) return 10;
                if (nt == TokenType.N_CIKL) return 11;
                if (nt == TokenType.N_SPIS_PEREM) return 15;
                break;
            case 19:
                if (nt == TokenType.N_EQ) return 33;
                break;
            case 24:
                if (nt == TokenType.N_SPIS_VYRAZH) return 37;
                if (nt == TokenType.N_VYRAZH) return 38;
                if (nt == TokenType.N_TERM) return 39;
                if (nt == TokenType.N_MNOZH) return 40;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 25:
                if (nt == TokenType.N_SPIS_VYRAZH) return 45;
                if (nt == TokenType.N_VYRAZH) return 38;
                if (nt == TokenType.N_TERM) return 39;
                if (nt == TokenType.N_MNOZH) return 40;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 27:
                if (nt == TokenType.N_USLOVIE) return 47;
                if (nt == TokenType.N_OPERAND) return 48;
                break;
            case 32:
                if (nt == TokenType.N_EQ) return 50;
                break;
            case 33:
                if (nt == TokenType.N_SPIS_VYRAZH) return 51;
                if (nt == TokenType.N_VYRAZH) return 38;
                if (nt == TokenType.N_TERM) return 39;
                if (nt == TokenType.N_MNOZH) return 40;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 42:
                if (nt == TokenType.N_VYRAZH) return 57;
                if (nt == TokenType.N_TERM) return 39;
                if (nt == TokenType.N_MNOZH) return 40;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 47:
                if (nt == TokenType.N_BLOK_SHAGA) return 58;
                break;
            case 48:
                if (nt == TokenType.N_ZNAK_SRAVN) return 60;
                break;
            case 50:
                if (nt == TokenType.N_SPIS_VYRAZH) return 67;
                if (nt == TokenType.N_VYRAZH) return 38;
                if (nt == TokenType.N_TERM) return 39;
                if (nt == TokenType.N_MNOZH) return 40;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 52:
                if (nt == TokenType.N_VYRAZH) return 68;
                if (nt == TokenType.N_TERM) return 39;
                if (nt == TokenType.N_MNOZH) return 40;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 53:
                if (nt == TokenType.N_TERM) return 69;
                if (nt == TokenType.N_MNOZH) return 40;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 54:
                if (nt == TokenType.N_TERM) return 70;
                if (nt == TokenType.N_MNOZH) return 40;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 55:
                if (nt == TokenType.N_MNOZH) return 71;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 56:
                if (nt == TokenType.N_MNOZH) return 72;
                if (nt == TokenType.N_OPERAND) return 41;
                break;
            case 58:
                if (nt == TokenType.N_OPER) return 74;
                if (nt == TokenType.N_OPIS) return 7;
                if (nt == TokenType.N_SOSTAVNOI) return 8;
                if (nt == TokenType.N_SHAG) return 9;
                if (nt == TokenType.N_N_PRISV) return 10;
                if (nt == TokenType.N_CIKL) return 11;
                if (nt == TokenType.N_SPIS_PEREM) return 15;
                break;
            case 59:
                if (nt == TokenType.N_SHAG) return 75;
                break;
            case 60:
                if (nt == TokenType.N_OPERAND) return 77;
                break;
            default:
                break;
        }
        return -1;
    }

    private boolean action() {
        int state = sost.isEmpty() ? 0 : sost.peek();
        TokenType t = cur();
        switch (state) {
            case 0:
                if (t == TokenType.KEYWORD_FUNC) { sdvig(1); return true; }
                break;
            case 1:
                if (t == TokenType.KEYWORD_MAIN) { sdvig(2); return true; }
                break;
            case 2:
                if (t == TokenType.LPAR) { sdvig(78); return true; }
                break;
            case 78:
                if (t == TokenType.RPAR) { sdvig(3); return true; }
                break;
            case 3:
                if (t == TokenType.LBRACE) { sdvig(4); return true; }
                break;
            case 4:
            case 13:
            case 18:
            case 58:
                if (t == TokenType.KEYWORD_VAR) { sdvig(12); return true; }
                if (t == TokenType.LBRACE)      { sdvig(13); return true; }
                if (t == TokenType.IDENTIFIER)  { sdvig(14); return true; }
                if (t == TokenType.KEYWORD_FOR) { sdvig(16); return true; }
                break;
            case 5:
                if (t == TokenType.RBRACE) { sdvig(17); return true; }
                if (t == TokenType.HASH)   { sdvig(18); return true; }
                break;
            case 6:
                return priv(1, TokenType.N_SPIS_OPER);
            case 7:
            case 8:
            case 9:
            case 10:
            case 11:
                return priv(1, TokenType.N_OPER);
            case 12:
                if (t == TokenType.IDENTIFIER) { sdvig(20); return true; }
                break;
            case 14:
                if (t == TokenType.INC) { sdvig(22); return true; }
                if (t == TokenType.DEC) { sdvig(23); return true; }
                if (t == TokenType.COMMA || t == TokenType.ASSIGN || t == TokenType.ASSIGN_SHORT) {
                    return priv(1, TokenType.N_SPIS_PEREM);
                }
                break;
            case 15:
                if (t == TokenType.ASSIGN_SHORT) { sdvig(24); return true; }
                if (t == TokenType.ASSIGN)       { sdvig(25); return true; }
                if (t == TokenType.COMMA)        { sdvig(26); return true; }
                break;
            case 16:
                if (t == TokenType.SEMICOLON) { sdvig(29); return true; }
                if (t == TokenType.IDENTIFIER) {
                    TokenType t2 = peek(1);
                    if (t2 == TokenType.COMMA || t2 == TokenType.ASSIGN || t2 == TokenType.ASSIGN_SHORT) {
                        sdvig(20);
                        return true;
                    }
                    if (isComparison(t2)) {
                        return priv(0, TokenType.N_BLOK_INIC);
                    }
                }
                if (t == TokenType.NUMBER_LITERAL) {
                    return priv(0, TokenType.N_BLOK_INIC);
                }
                break;
            case 17:
                if (t == TokenType.DOLLAR) { sdvig(30); return true; }
                break;
            case 19:
                if (t == TokenType.KEYWORD_INT)  { sdvig(32); return true; }
                if (t == TokenType.ASSIGN)       { sdvig(34); return true; }
                if (t == TokenType.ASSIGN_SHORT) { sdvig(35); return true; }
                if (t == TokenType.COMMA)        { sdvig(26); return true; }
                break;
            case 20:
                return priv(1, TokenType.N_SPIS_PEREM);
            case 21:
                if (t == TokenType.RBRACE) { sdvig(36); return true; }
                if (t == TokenType.HASH)   { sdvig(18); return true; }
                break;
            case 22:
            case 23:
                return priv(2, TokenType.N_SHAG);
            case 24:
            case 25:
            case 33:
            case 50:
            case 52:
            case 53:
            case 54:
            case 55:
            case 56:
            case 42:
                if (t == TokenType.LPAR)           { sdvig(42); return true; }
                if (t == TokenType.IDENTIFIER)     { sdvig(43); return true; }
                if (t == TokenType.NUMBER_LITERAL) { sdvig(44); return true; }
                break;
            case 26:
                if (t == TokenType.IDENTIFIER) { sdvig(46); return true; }
                break;
            case 27:
                if (t == TokenType.IDENTIFIER)     { sdvig(43); return true; }
                if (t == TokenType.NUMBER_LITERAL) { sdvig(44); return true; }
                break;
            case 28:
                if (t == TokenType.SEMICOLON) { sdvig(49); return true; }
                break;
            case 29:
                return priv(1, TokenType.N_BLOK_INIC);
            case 30:
                return priv(8, TokenType.N_PROG);
            case 31:
                return priv(3, TokenType.N_SPIS_OPER);
            case 32:
                if (t == TokenType.ASSIGN)       { sdvig(34); return true; }
                if (t == TokenType.ASSIGN_SHORT) { sdvig(35); return true; }
                if (t == TokenType.HASH || t == TokenType.RBRACE) {
                    return priv(3, TokenType.N_OPIS);
                }
                break;
            case 34:
            case 35:
                return priv(1, TokenType.N_EQ);
            case 36:
                return priv(3, TokenType.N_SOSTAVNOI);
            case 37:
            case 45:
                if (t == TokenType.COMMA) { sdvig(52); return true; }
                if (t == TokenType.HASH || t == TokenType.RBRACE || t == TokenType.SEMICOLON) {
                    return priv(3, TokenType.N_N_PRISV);
                }
                break;
            case 38:
                if (t == TokenType.PLUS)  { sdvig(53); return true; }
                if (t == TokenType.MINUS) { sdvig(54); return true; }
                if (t == TokenType.COMMA || t == TokenType.HASH || t == TokenType.RBRACE || t == TokenType.SEMICOLON) {
                    return priv(1, TokenType.N_SPIS_VYRAZH);
                }
                break;
            case 39:
                if (t == TokenType.STAR)  { sdvig(55); return true; }
                if (t == TokenType.SLASH) { sdvig(56); return true; }
                if (t == TokenType.PLUS || t == TokenType.MINUS || t == TokenType.RPAR
                        || t == TokenType.COMMA || t == TokenType.HASH || t == TokenType.RBRACE || t == TokenType.SEMICOLON) {
                    return priv(1, TokenType.N_VYRAZH);
                }
                break;
            case 40:
                return priv(1, TokenType.N_TERM);
            case 41:
                return priv(1, TokenType.N_MNOZH);
            case 43:
            case 44:
                return priv(1, TokenType.N_OPERAND);
            case 46:
                return priv(3, TokenType.N_SPIS_PEREM);
            case 47:
                if (t == TokenType.SEMICOLON) { sdvig(59); return true; }
                if (t == TokenType.KEYWORD_VAR || t == TokenType.LBRACE
                        || t == TokenType.KEYWORD_FOR || t == TokenType.IDENTIFIER) {
                    return priv(0, TokenType.N_BLOK_SHAGA);
                }
                break;
            case 48:
                if (t == TokenType.GREATER_EQUAL) { sdvig(61); return true; }
                if (t == TokenType.GREATER)       { sdvig(62); return true; }
                if (t == TokenType.LESS_EQUAL)    { sdvig(63); return true; }
                if (t == TokenType.LESS)          { sdvig(64); return true; }
                if (t == TokenType.EQUAL_EQUAL)   { sdvig(65); return true; }
                if (t == TokenType.NOT_EQUAL)     { sdvig(66); return true; }
                break;
            case 49:
                return priv(2, TokenType.N_BLOK_INIC);
            case 51:
                if (t == TokenType.COMMA) { sdvig(52); return true; }
                if (t == TokenType.HASH || t == TokenType.RBRACE) {
                    return priv(4, TokenType.N_OPIS);
                }
                break;
            case 57:
                if (t == TokenType.RPAR)  { sdvig(73); return true; }
                if (t == TokenType.PLUS)  { sdvig(53); return true; }
                if (t == TokenType.MINUS) { sdvig(54); return true; }
                break;
            case 59:
                if (t == TokenType.IDENTIFIER) {
                    TokenType t2 = peek(1);
                    if (t2 == TokenType.INC || t2 == TokenType.DEC) {
                        sdvig(76);
                        return true;
                    }
                    if (t2 == TokenType.COMMA || t2 == TokenType.ASSIGN || t2 == TokenType.ASSIGN_SHORT) {
                        return priv(1, TokenType.N_BLOK_SHAGA);
                    }
                }
                if (t == TokenType.KEYWORD_VAR || t == TokenType.LBRACE || t == TokenType.KEYWORD_FOR) {
                    return priv(1, TokenType.N_BLOK_SHAGA);
                }
                break;
            case 60:
                if (t == TokenType.IDENTIFIER)     { sdvig(43); return true; }
                if (t == TokenType.NUMBER_LITERAL) { sdvig(44); return true; }
                break;
            case 61:
            case 62:
            case 63:
            case 64:
            case 65:
            case 66:
                return priv(1, TokenType.N_ZNAK_SRAVN);
            case 67:
                if (t == TokenType.COMMA) { sdvig(52); return true; }
                if (t == TokenType.HASH || t == TokenType.RBRACE) {
                    return priv(5, TokenType.N_OPIS);
                }
                break;
            case 68:
                if (t == TokenType.PLUS)  { sdvig(53); return true; }
                if (t == TokenType.MINUS) { sdvig(54); return true; }
                if (t == TokenType.COMMA || t == TokenType.HASH || t == TokenType.RBRACE || t == TokenType.SEMICOLON) {
                    return priv(3, TokenType.N_SPIS_VYRAZH);
                }
                break;
            case 69:
            case 70:
                if (t == TokenType.STAR)  { sdvig(55); return true; }
                if (t == TokenType.SLASH) { sdvig(56); return true; }
                if (t == TokenType.PLUS || t == TokenType.MINUS || t == TokenType.RPAR
                        || t == TokenType.COMMA || t == TokenType.HASH || t == TokenType.RBRACE || t == TokenType.SEMICOLON) {
                    return priv(3, TokenType.N_VYRAZH);
                }
                break;
            case 71:
            case 72:
                return priv(3, TokenType.N_TERM);
            case 73:
                return priv(3, TokenType.N_MNOZH);
            case 74:
                return priv(5, TokenType.N_CIKL);
            case 75:
                return priv(2, TokenType.N_BLOK_SHAGA);
            case 76:
                if (t == TokenType.INC) { sdvig(22); return true; }
                if (t == TokenType.DEC) { sdvig(23); return true; }
                break;
            case 77:
                return priv(3, TokenType.N_USLOVIE);
            default:
                break;
        }
        errKod = state;
        return false;
    }

    private boolean isComparison(TokenType t) {
        return t == TokenType.GREATER_EQUAL
                || t == TokenType.GREATER
                || t == TokenType.LESS_EQUAL
                || t == TokenType.LESS
                || t == TokenType.EQUAL_EQUAL
                || t == TokenType.NOT_EQUAL;
    }

    public static String errorMessage(int state, Token actual) {
        String met = actual.getType() == TokenType.DOLLAR
                ? "конец программы ($)"
                : "'" + actual.getValue() + "' (" + actual.getType() + ")";
        String expected;
        switch (state) {
            case 0:  expected = "ключевое слово 'func'"; break;
            case 1:  expected = "ключевое слово 'main'"; break;
            case 2:  expected = "открывающая круглая скобка '('"; break;
            case 78: expected = "закрывающая круглая скобка ')'"; break;
            case 3:  expected = "открывающая фигурная скобка '{'"; break;
            case 4:
            case 13:
            case 18:
            case 58: expected = "оператор ('var', '{', 'for' или идентификатор)"; break;
            case 5:
            case 21: expected = "разделитель '#' или закрывающая скобка '}'"; break;
            case 12:
            case 26: expected = "идентификатор (имя переменной)"; break;
            case 14: expected = "'++', '--', '=', ':=' или ','"; break;
            case 15: expected = "'=', ':=' или ','"; break;
            case 16: expected = "блок инициализации (идентификатор или ';') или условие цикла"; break;
            case 17: expected = "маркер конца программы '$'"; break;
            case 19: expected = "тип 'int', ',', '=' или ':='"; break;
            case 24:
            case 25:
            case 33:
            case 42:
            case 50:
            case 52:
            case 53:
            case 54:
            case 55:
            case 56: expected = "идентификатор, число или '('"; break;
            case 27:
            case 60: expected = "операнд (идентификатор или число)"; break;
            case 28: expected = "точка с запятой ';'"; break;
            case 32: expected = "'=', ':=' или разделитель оператора ('#', '}')"; break;
            case 47: expected = "';' или тело цикла ('var', '{', 'for', идентификатор)"; break;
            case 48: expected = "знак сравнения ('>=', '>', '<=', '<', '==', '!=')"; break;
            case 57: expected = "')', '+' или '-'"; break;
            case 59: expected = "шаг цикла (идентификатор) или тело цикла ('var', '{', 'for')"; break;
            case 76: expected = "'++' или '--'"; break;
            default: expected = "корректная лексема для состояния " + state; break;
        }
        return String.format("Ожидалось %s, а встретился %s (строка %d, позиция %d)",
                expected, met, actual.getLine(), actual.getColumn());
    }

    public int prog() {
        sost.clear();
        razb.clear();
        valStack.clear();
        index = 0;
        errKod = -1;
        sost.push(0);
        while (true) {
            int state = sost.peek();
            TokenType t = cur();
//            System.out.printf("state=%-3d razb=%-45s tok=%-14s index=%d%n",
//                    state, razb, t, index);
            if (state == 29 && t == TokenType.DOLLAR) {
                return -1;
            }
            if (!action()) {
                return errKod;
            }
        }
    }
}