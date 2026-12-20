package CourseWork;

public enum TokenType {
    // Ключевые слова
    KEYWORD_FUNC,
    KEYWORD_MAIN,
    KEYWORD_VAR,
    KEYWORD_INT,
    KEYWORD_FOR,

    // Идентификаторы и числа
    IDENTIFIER,
    NUMBER_LITERAL,

    // Разделители и маркер конца программы
    LPAR,
    RPAR,
    LBRACE,
    RBRACE,
    COMMA,
    SEMICOLON,
    HASH,
    DOLLAR,

    // Операторы присваивания, арифметики и сравнения
    ASSIGN,
    ASSIGN_SHORT,
    INC,
    DEC,
    PLUS,
    MINUS,
    STAR,
    SLASH,
    GREATER,
    LESS,
    GREATER_EQUAL,
    LESS_EQUAL,
    EQUAL_EQUAL,
    NOT_EQUAL,

    // Нетерминалы грамматики для стека разбора LR
    N_PROG,
    N_SPIS_OPER,
    N_OPER,
    N_OPIS,
    N_SOSTAVNOI,
    N_SHAG,
    N_N_PRISV,
    N_CIKL,
    N_EQ,
    N_SPIS_PEREM,
    N_SPIS_VYRAZH,
    N_BLOK_INIC,
    N_BLOK_SHAGA,
    N_USLOVIE,
    N_OPERAND,
    N_ZNAK_SRAVN,
    N_VYRAZH,
    N_TERM,
    N_MNOZH,

    EOF,
    ERROR
}