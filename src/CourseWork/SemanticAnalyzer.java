package CourseWork;

import java.util.*;

public class SemanticAnalyzer {

    public static class VarInfo {
        public String name;
        public String type;      // "int"
        public String value;
        public boolean initialized;

        public VarInfo(String name, String type) {
            this.name = name;
            this.type = type;
            this.value = null;
            this.initialized = false;
        }

        @Override
        public String toString() {
            return String.format("%-8s %-6s %-10s %s",
                    name, type,
                    value == null ? "-" : value,
                    initialized ? "да" : "нет");
        }
    }

    private final Deque<String> varStack = new ArrayDeque<>();
    private final Map<String, VarInfo> varTable = new LinkedHashMap<>();
    private final List<String> log = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    private String currentType = "int";
    private String currentValue = null;
    private String currentTarget = null;

    // D1 - начало/завершение программы main
    public void d1_programStart(String name) {
        log.add("[D1] Программа: " + name);
    }

    // D4 - поместить имя переменной в стек
    public void d4_pushVar(String name) {
        varStack.push(name);
        log.add("[D4] Переменная помещена в стек: " + name);
    }

    // D5 - сохранить тип
    public void d5_saveType(String type) {
        currentType = type;
        log.add("[D5] Сохранён тип: " + type);
    }

    // D3 - внести переменную и тип в таблицу
    public void d3_addVarToTable(String name, String type) {
        if (varTable.containsKey(name)) {
            errors.add("D3: переменная '" + name + "' уже объявлена");
            return;
        }
        varTable.put(name, new VarInfo(name, type));
        log.add("[D3] В таблицу внесена переменная: " + name + " (" + type + ")");
    }

    // D2 - перенести все переменные из стека в таблицу
    public void d2_moveStackToTable() {
        log.add("[D2] Перенос переменных из стека в таблицу...");
        while (!varStack.isEmpty()) {
            String name = varStack.pop();
            d3_addVarToTable(name, currentType);
        }
    }

    // D6 - начальное значение из литерала
    public void d6_saveLiteralInitial(String literal) {
        currentValue = literal;
        log.add("[D6] Начальное значение из литерала: " + literal);
    }

    // D7 - начальное значение из переменной
    public void d7_saveVarInitial(String varName) {
        if (!varTable.containsKey(varName)) {
            errors.add("D7: переменная '" + varName + "' не объявлена");
            return;
        }
        VarInfo src = varTable.get(varName);
        currentValue = src.value != null ? src.value : varName;
        log.add("[D7] Начальное значение из переменной: " + varName);
    }

    // D15 - сохранить значение в выражении
    public void d15_saveValue(String value) {
        currentValue = value;
        log.add("[D15] Сохранено значение: " + value);
    }

    // D10 - проверить объявление и тип переменной
    public void d10_checkTypeAndConvert(String varName) {
        if (!varTable.containsKey(varName)) {
            errors.add("D10: переменная '" + varName + "' не найдена в таблице");
            return;
        }
        VarInfo vi = varTable.get(varName);
        log.add("[D10] Проверка переменной '" + varName + "' (тип: " + vi.type + ")");
        if (currentValue != null && "int".equals(vi.type)) {
            String[] parts = currentValue.split("[^a-zA-Z0-9_]+");
            for (String part : parts) {
                if (part.isEmpty()) continue;
                try {
                    Integer.parseInt(part);
                } catch (NumberFormatException e) {
                    if (!varTable.containsKey(part)) {
                        errors.add("D10: идентификатор '" + part + "' не объявлен");
                    }
                }
            }
        }
    }

    // (D10)! - сохранить значение в переменной
    public void d10_saveValueToVar(String varName) {
        if (!varTable.containsKey(varName)) {
            errors.add("(D10)!: переменная '" + varName + "' не найдена");
            return;
        }
        VarInfo vi = varTable.get(varName);
        vi.value = currentValue;
        vi.initialized = true;
        log.add("[(D10)!] Значение '" + currentValue + "' сохранено в переменной: " + varName);
    }

    // Удобно для :=, если переменной ещё нет, добавляем её
    public void ensureDeclaredForShortAssign(String varName) {
        if (!varTable.containsKey(varName)) {
            d3_addVarToTable(varName, "int");
        }
    }

    // Удобно для ++ / --
    public void checkIncrement(String varName) {
        if (!varTable.containsKey(varName)) {
            errors.add("D10: переменная '" + varName + "' не объявлена перед ++/--");
        }
    }

    public void setCurrentTarget(String name) { this.currentTarget = name; }
    public String getCurrentTarget() { return currentTarget; }
    public String getCurrentValue() { return currentValue; }

    public boolean hasErrors() { return !errors.isEmpty(); }
    public List<String> getErrors() { return errors; }
    public List<String> getLog() { return log; }

    public String formatVarTable() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Таблица переменных ===\n");
        sb.append(String.format("%-8s %-6s %-10s %-5s%n", "Имя", "Тип", "Значение", "Иниц."));
        sb.append("----------------------------------\n");
        for (VarInfo vi : varTable.values()) {
            sb.append(vi).append("\n");
        }
        return sb.toString();
    }

    public void printVarTable() {
        System.out.println("\n" + formatVarTable());
    }
}