package de.dronemod.scripting.runtime;

import de.dronemod.scripting.lexer.Lexer;
import de.dronemod.scripting.parser.Parser;
import de.dronemod.scripting.parser.ast.Statement;

import java.util.List;
import java.util.Map;

public class InterpreterTest {

    public static void main(String[] args) {
        String source = """
                continue
                """;

        Lexer lexer = new Lexer(source);
        Parser parser = new Parser(lexer.tokenize());

        List<Statement> statements = parser.parse();

        Interpreter interpreter = new Interpreter();
        interpreter.interpret(statements);

        for (Map.Entry<String, Object> entry : interpreter.getVariables().entrySet()) {
            System.out.println(entry.getKey() + " = " + entry.getValue());
        }
    }
}