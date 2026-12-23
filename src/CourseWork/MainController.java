package CourseWork;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

public class MainController {

    @FXML private TextArea codeArea;
    @FXML private TextArea outputArea;
    @FXML private Label statusLabel;
    @FXML private Label tokensCountLabel;

    @FXML
    public void initialize() {
        loadExampleDefault();
    }

    @FXML
    private void openFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Открыть исходный код");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Текстовые файлы", "*.txt", "*.go"));
        File file = fc.showOpenDialog(codeArea.getScene().getWindow());
        if (file == null) return;
        try {
            codeArea.setText(Files.readString(file.toPath(), StandardCharsets.UTF_8));
            setStatus("Файл загружен", "#334155");
        } catch (IOException e) {
            outputArea.setText("Ошибка чтения файла: " + e.getMessage());
            setStatus("ОШИБКА", "#dc2626");
        }
    }

    @FXML
    private void clearAll() {
        codeArea.clear();
        outputArea.clear();
        tokensCountLabel.setText("Токенов: 0");
        setStatus("Готов", "#475569");
    }

    @FXML
    private void runLexer() {
        Lexer lexer = new Lexer(codeArea.getText());
        lexer.analyze();
        List<Token> tokens = lexer.getTokens();

        StringBuilder sb = new StringBuilder();
        sb.append("=== ЛЕКСИЧЕСКИЙ АНАЛИЗ ===\n");
        sb.append(String.format("%-4s %-18s %-14s %-8s %s%n", "№", "Тип", "Значение", "Строка", "Поз."));
        sb.append("-".repeat(58)).append("\n");

        int errors = 0;
        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            sb.append(String.format("%-4d %-18s %-14s %-8d %d%n",
                    i + 1, t.getType(), t.getValue(), t.getLine(), t.getColumn()));
            if (t.getError() != null) {
                errors++;
                sb.append("   -> ОШИБКА: ").append(t.getError()).append("\n");
            }
        }

        tokensCountLabel.setText("Токенов: " + tokens.size());
        outputArea.setText(sb.toString());
        if (errors == 0) {
            setStatus("Лексика: ОК", "#16a34a");
        } else {
            setStatus("Лексическая ошибка (" + errors + ")", "#dc2626");
        }
    }

    @FXML
    private void showGrammar() {
        outputArea.setText("""
                === ГРАММАТИКА ПОДМНОЖЕСТВА GO (LR) ===
                <прог>        ::= func main() { <спис_опер> } $
                <спис_опер>   ::= <опер> | <спис_опер> # <опер>
                <опер>        ::= <опис> | <составной> | <шаг> | <н_присв> | <цикл>
                <составной>   ::= { <спис_опер> }
                <шаг>         ::= id++ | id--
                <опис>        ::= var <спис_перем> int
                                | var <спис_перем> int <eq> <спис_выраж>
                                | var <спис_перем> <eq> <спис_выраж>
                <eq>          ::= = | :=
                <спис_перем>  ::= id | <спис_перем> , id
                <спис_выраж>  ::= <выраж> | <спис_выраж> , <выраж>
                <н_присв>     ::= <спис_перем> := <спис_выраж> | <спис_перем> = <спис_выраж>
                <цикл>        ::= for <блок_иниц> <условие> <блок_шага> <опер>
                <блок_иниц>   ::= <н_присв> ; | ; | ε
                <блок_шага>   ::= ; <шаг> | ; | ε
                <условие>     ::= <операнд> <знак_сравн> <операнд>
                <операнд>     ::= id | lit
                <знак_сравн>  ::= >= | > | <= | < | == | !=
                <выраж>       ::= <выраж> + <терм> | <выраж> - <терм> | <терм>
                <терм>        ::= <терм> * <множ> | <терм> / <множ> | <множ>
                <множ>        ::= <операнд> | ( <выраж> )
                Примечание: символы # и $ подставляются лексером автоматически.
                """);
        setStatus("Грамматика (LR)", "#312e81");
    }

    @FXML
    private void runAll() {
        Lexer lexer = new Lexer(codeArea.getText());
        lexer.analyze();
        List<Token> tokens = lexer.getTokens();
        tokensCountLabel.setText("Токенов: " + tokens.size());

        StringBuilder sb = new StringBuilder();
        for (Token t : tokens) {
            if (t.getError() != null) {
                sb.append("ЛЕКСИЧЕСКАЯ ОШИБКА: ").append(t.getError())
                        .append(" (строка ").append(t.getLine())
                        .append(", поз. ").append(t.getColumn()).append(")\n");
                outputArea.setText(sb.toString());
                setStatus("ОШИБКА: лексика", "#dc2626");
                return;
            }
        }

        SyntaxLR parser = new SyntaxLR(lexer);
        int code = parser.prog();

        if (code != -1) {
            sb.append("=== LR-АНАЛИЗ: ОШИБКА ===\n");
            sb.append("Состояние автомата: ").append(code).append("\n");
            sb.append(SyntaxLR.errorMessage(code, parser.getTok())).append("\n");
            outputArea.setText(sb.toString());
            setStatus("ОШИБКА: состояние " + code, "#dc2626");
            return;
        }

        SemanticAnalyzer sem = parser.getSemanticAnalyzer();
        if (sem.hasErrors()) {
            sb.append("=== СЕМАНТИЧЕСКИЕ ОШИБКИ ===\n");
            sb.append(String.join("\n", sem.getErrors())).append("\n\n");
            sb.append(sem.formatVarTable());
            outputArea.setText(sb.toString());
            setStatus("ОШИБКА: семантика", "#dc2626");
            return;
        }

        sb.append("=== LR-АНАЛИЗ И СЕМАНТИКА: УСПЕШНО ===\n");
        sb.append("Всего токенов: ").append(tokens.size()).append("\n\n");
        sb.append(sem.formatVarTable()).append("\n");
        sb.append("=== Лог семантических действий ===\n");
        sb.append(String.join("\n", sem.getLog()));
        outputArea.setText(sb.toString());
        setStatus("УСПЕХ: LR + семантика", "#16a34a");
    }

    private void setStatus(String text, String colorHex) {
        statusLabel.setText(text);
        statusLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: " + colorHex + ";");
    }

    // --- Успешные программы ---

    @FXML
    private void loadExampleDefault() {
        codeArea.setText("""
                func main() {
                    sum := 0
                    i := 10
                    for ; i >= 5 {
                        sum = sum + i
                        i--
                    }
                }""");
    }

    @FXML
    private void loadExampleArithmetic() {
        codeArea.setText("""
                func main() {
                    var a, b int
                    a = 5
                    b = (a + 3) * 2
                }""");
    }

    @FXML
    private void loadExampleFullFor() {
        codeArea.setText("""
                func main() {
                    for i := 0; i < 5; i++ {
                        var k int = 1
                    }
                }""");
    }

    // --- Ошибки (по одной каждого вида) ---

    @FXML
    private void loadExampleErrLex() {
        codeArea.setText("""
                func main() {
                    x := 5 @ 2
                }""");
    }

    @FXML
    private void loadExampleErrNoFunc() {
        codeArea.setText("""
                main() {
                    x := 1
                }""");
    }

    @FXML
    private void loadExampleErrNoHash() {
        codeArea.setText("""
                func main() {
                    y = 10
                }""");
    }
}