package de.dronemod.scripting.runtime;

import de.dronemod.scripting.lexer.Lexer;
import de.dronemod.scripting.parser.Parser;
import de.dronemod.scripting.parser.ast.Statement;

import java.util.List;
import java.util.Map;

public class InterpreterTest {

    public static void main(String[] args) {
        Interpreter interpreter = new Interpreter();

        // First execution
        String firstSource = """
            a = 10
            print(a)
            """;

        runScript(interpreter, firstSource);

        // Second execution
        String secondSource = """
            print(a)
            """;

        runScript(interpreter, secondSource);
    }

    private static void runScript(Interpreter interpreter, String source) {
        Lexer lexer = new Lexer(source);
        Parser parser = new Parser(lexer.tokenize());

        List<Statement> statements = parser.parse();

        try {
            interpreter.interpret(statements);
        } catch (RuntimeException exception) {
            System.out.println(exception.getMessage());

            if (exception.hasPosition()) {
                System.out.println(
                        "Line: " + exception.getLine()
                                + ", Column: " + exception.getColumn()
                );
            }
        }

        for (Map.Entry<String, Object> entry : interpreter.getVariables().entrySet()) {
            System.out.println(entry.getKey() + " = " + entry.getValue());
        }
    }

}