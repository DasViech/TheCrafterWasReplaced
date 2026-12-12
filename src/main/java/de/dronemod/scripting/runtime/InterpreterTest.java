package de.dronemod.scripting.runtime;

import de.dronemod.scripting.lexer.Lexer;
import de.dronemod.scripting.parser.Parser;
import de.dronemod.scripting.parser.ast.Statement;

import java.util.List;
import java.util.Map;

public class InterpreterTest {

    public static void main(String[] args) {
        Interpreter interpreter = new Interpreter();

        String source = """
        print("Start")

        for i in range(5):
            if i == 2:
                print("Skipping 2")
                continue

            print(i)

        print("Loop finished")

        for j in range(5):
            if j == 3:
                print("Breaking at 3")
                break

            print(j)

        print("Finished")
        """;

        Lexer lexer = new Lexer(source);
        Parser parser = new Parser(lexer.tokenize());

        List<Statement> statements = parser.parse();

        interpreter.interpret(statements);

// Erstes Statement ausführen
        interpreter.executeNext();

// Interpreter pausieren
        interpreter.pause();
        System.out.println(interpreter.getState());

// Versuch, während der Pause weiter auszuführen
        interpreter.executeNext();

// Fortsetzen
        interpreter.resume();
        System.out.println(interpreter.getState());

// Restliches Skript ausführen
        while (interpreter.executeNext()) {
            // Continue executing
        }

        System.out.println(interpreter.getState());
    }

    private static void runScript(Interpreter interpreter, String source) {
        Lexer lexer = new Lexer(source);
        Parser parser = new Parser(lexer.tokenize());

        List<Statement> statements = parser.parse();

        try {
            interpreter.interpret(statements);
            System.out.println(interpreter.getState());

            while (interpreter.executeNext()) {
                // Continue executing
            }
            System.out.println(interpreter.getState());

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