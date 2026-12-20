package CourseWork;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        String filePath = args.length > 0 ? args[0] : "input.txt";

        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            System.err.println("Файл " + filePath + " не найден!");
            return;
        }

        String inputText;
        try {
            inputText = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Ошибка чтения файла: " + e.getMessage());
            return;
        }

        System.out.println("=== Входной текст программы ===");
        System.out.println(inputText);
        System.out.println();

        Lexer lexer = new Lexer(inputText);
        lexer.analyze();

        List<Token> tokens = lexer.getTokens();
        long errCount = tokens.stream().filter(Token::hasError).count();

        if (errCount > 0) {
            System.out.println("=== Обнаружены лексические ошибки ===");
            for (Token t : tokens) {
                if (t.hasError()) {
                    System.out.println(" - строка " + t.getLine()
                            + ", позиция " + t.getColumn() + ": " + t.getError());
                }
            }
            return;
        }

        System.out.println("=== Нисходящий анализ (LL) ===");
        SyntaxL parserLL = new SyntaxL(lexer);
        int kodLL = parserLL.prog();
        if (kodLL == -1) {
            System.out.println("СИНТАКСИЧЕСКИЙ АНАЛИЗ (LL): УСПЕХ");
        } else {
            System.out.println("СИНТАКСИЧЕСКАЯ ОШИБКА (LL, код " + kodLL + "):");
            System.out.println(SyntaxL.errorMessage(kodLL, parserLL.getTok()));
        }

        System.out.println();

        System.out.println("=== Восходящий анализ ===");
        SyntaxLR parserLR = new SyntaxLR(lexer);
        int kodLR = parserLR.prog();
        if (kodLR == -1) {
            System.out.println("СИНТАКСИЧЕСКИЙ АНАЛИЗ (LR): УСПЕХ");
        } else {
            System.out.println("СИНТАКСИЧЕСКАЯ ОШИБКА (LR, состояние " + kodLR + "):");
            System.out.println(SyntaxLR.errorMessage(kodLR, parserLR.getTok()));
        }
    }
}