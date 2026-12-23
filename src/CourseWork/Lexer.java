package CourseWork;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Lexer {
    private final String input;
    private int pos;
    private int line;
    private int column;
    private final List<Token> tokens = new ArrayList<>();

    private static final int MAX_IDENTIFIER_LENGTH = 8;

    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();
    static {
        KEYWORDS.put("func", TokenType.KEYWORD_FUNC);
        KEYWORDS.put("main", TokenType.KEYWORD_MAIN);
        KEYWORDS.put("var",  TokenType.KEYWORD_VAR);
        KEYWORDS.put("int",  TokenType.KEYWORD_INT);
        KEYWORDS.put("for",  TokenType.KEYWORD_FOR);
    }

    private static final Map<Character, TokenType> SINGLE_DELIMITERS = new HashMap<>();
    static {
        SINGLE_DELIMITERS.put('(', TokenType.LPAR);
        SINGLE_DELIMITERS.put(')', TokenType.RPAR);
        SINGLE_DELIMITERS.put('{', TokenType.LBRACE);
        SINGLE_DELIMITERS.put('}', TokenType.RBRACE);
        SINGLE_DELIMITERS.put(',', TokenType.COMMA);
        SINGLE_DELIMITERS.put(';', TokenType.SEMICOLON);
        SINGLE_DELIMITERS.put('+', TokenType.PLUS);
        SINGLE_DELIMITERS.put('-', TokenType.MINUS);
        SINGLE_DELIMITERS.put('*', TokenType.STAR);
        SINGLE_DELIMITERS.put('/', TokenType.SLASH);
        SINGLE_DELIMITERS.put('=', TokenType.ASSIGN);
        SINGLE_DELIMITERS.put('>', TokenType.GREATER);
        SINGLE_DELIMITERS.put('<', TokenType.LESS);
    }

    public Lexer(String input) {
        this.input = input;
        this.pos = 0;
        this.line = 1;
        this.column = 1;
    }

    public List<Token> getTokens() { return tokens; }

    public void analyze() {
        while (pos < input.length()) {
            char c = input.charAt(pos);

            if (Character.isWhitespace(c)) {
                advance();
                continue;
            }

            if (Character.isLetter(c) || c == '_') {
                readIdentifierOrKeyword();
                continue;
            }

            if (Character.isDigit(c)) {
                readNumber();
                continue;
            }

            if (c == ':' && peek(1) == '=') {
                addToken(TokenType.ASSIGN_SHORT, ":=", 2);
                continue;
            }
            if (c == '=' && peek(1) == '=') {
                addToken(TokenType.EQUAL_EQUAL, "==", 2);
                continue;
            }
            if (c == '!' && peek(1) == '=') {
                addToken(TokenType.NOT_EQUAL, "!=", 2);
                continue;
            }
            if (c == '>' && peek(1) == '=') {
                addToken(TokenType.GREATER_EQUAL, ">=", 2);
                continue;
            }
            if (c == '<' && peek(1) == '=') {
                addToken(TokenType.LESS_EQUAL, "<=", 2);
                continue;
            }
            if (c == '+' && peek(1) == '+') {
                addToken(TokenType.INC, "++", 2);
                continue;
            }
            if (c == '-' && peek(1) == '-') {
                addToken(TokenType.DEC, "--", 2);
                continue;
            }

            TokenType singleType = SINGLE_DELIMITERS.get(c);
            if (singleType != null) {
                addToken(singleType, String.valueOf(c), 1);
                continue;
            }

            tokens.add(new Token(TokenType.ERROR, String.valueOf(c), line, column,
                    "Неизвестный символ '" + c + "'"));
            advance();
        }

        insertAutoHashes();

        if (tokens.isEmpty() || tokens.get(tokens.size() - 1).getType() != TokenType.DOLLAR) {
            tokens.add(new Token(TokenType.DOLLAR, "$", line, column, null));
        }
        tokens.add(new Token(TokenType.EOF, "EOF", line, column, null));
    }

    private void insertAutoHashes() {
        List<Token> result = new ArrayList<>();
        for (int i = 0; i < tokens.size(); i++) {
            Token curr = tokens.get(i);
            result.add(curr);

            if (i + 1 < tokens.size()) {
                Token next = tokens.get(i + 1);
                if (next.getLine() > curr.getLine()
                        && canEndStatement(curr.getType())
                        && next.getType() != TokenType.RBRACE
                        && next.getType() != TokenType.HASH
                        && next.getType() != TokenType.DOLLAR
                        && next.getType() != TokenType.EOF) {
                    result.add(new Token(TokenType.HASH, "#", curr.getLine(), curr.getColumn() + 1, null));
                }
            }
        }
        tokens.clear();
        tokens.addAll(result);
    }

    private boolean canEndStatement(TokenType type) {
        return type == TokenType.IDENTIFIER
                || type == TokenType.NUMBER_LITERAL
                || type == TokenType.KEYWORD_INT
                || type == TokenType.RPAR
                || type == TokenType.INC
                || type == TokenType.DEC
                || type == TokenType.RBRACE;
    }

    private char peek(int offset) {
        int i = pos + offset;
        return i < input.length() ? input.charAt(i) : '\0';
    }

    private void addToken(TokenType type, String value, int count) {
        tokens.add(new Token(type, value, line, column, null));
        for (int i = 0; i < count; i++) {
            advance();
        }
    }

    private void readIdentifierOrKeyword() {
        int startLine = line;
        int startColumn = column;
        StringBuilder sb = new StringBuilder();

        while (pos < input.length()
                && (Character.isLetterOrDigit(input.charAt(pos)) || input.charAt(pos) == '_')) {
            sb.append(input.charAt(pos));
            advance();
        }

        String word = sb.toString();
        String error = null;

        if (!KEYWORDS.containsKey(word) && word.length() > MAX_IDENTIFIER_LENGTH) {
            error = "Идентификатор \"" + word + "\" превышает "
                    + MAX_IDENTIFIER_LENGTH + " символов";
            word = word.substring(0, MAX_IDENTIFIER_LENGTH);
        }

        TokenType kwType = KEYWORDS.get(word);
        if (kwType != null) {
            tokens.add(new Token(kwType, word, startLine, startColumn, null));
        } else {
            tokens.add(new Token(TokenType.IDENTIFIER, word, startLine, startColumn, error));
        }
    }

    private void readNumber() {
        int startLine = line;
        int startColumn = column;
        StringBuilder sb = new StringBuilder();

        while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
            sb.append(input.charAt(pos));
            advance();
        }

        tokens.add(new Token(TokenType.NUMBER_LITERAL, sb.toString(),
                startLine, startColumn, null));
    }

    private void advance() {
        if (pos < input.length()) {
            if (input.charAt(pos) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
            pos++;
        }
    }
}