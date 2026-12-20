package CourseWork;

public class Token {
    private final TokenType type;
    private final String value;
    private final int line;
    private final int column;
    private final String error;

    public Token(TokenType type) {
        this(type, "", 0, 0, null);
    }

    public Token(TokenType type, String value, int line, int column, String error) {
        this.type = type;
        this.value = value;
        this.line = line;
        this.column = column;
        this.error = error;
    }

    public TokenType getType() { return type; }
    public String getValue() { return value; }
    public int getLine() { return line; }
    public int getColumn() { return column; }
    public String getError() { return error; }

    public boolean hasError() {
        return error != null && !error.isEmpty();
    }

    @Override
    public String toString() {
        return String.format("[%-14s] \"%s\" (строка %d, позиция %d)",
                type, value, line, column);
    }
}