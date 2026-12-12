package de.dronemod.scripting.controller;

import de.dronemod.entity.DroneEntity;
import de.dronemod.scripting.lexer.Lexer;
import de.dronemod.scripting.lexer.Token;
import de.dronemod.scripting.parser.Parser;
import de.dronemod.scripting.parser.ast.Statement;
import de.dronemod.scripting.runtime.Interpreter;

import java.util.List;

public class DroneScriptController {

    private final DroneEntity drone;
    private final Interpreter interpreter;
    private boolean running;

    public DroneScriptController(DroneEntity drone) {
        this.drone = drone;
        this.interpreter = new Interpreter();
        this.running = false;
    }

    public void startScript(String source) {
        if (running) {
            return;
        }

        running = true;

        try {
            Lexer lexer = new Lexer(source);
            List<Token> tokens = lexer.tokenize();

            Parser parser = new Parser(tokens);
            List<Statement> statements = parser.parse();

            interpreter.interpret(statements);
        }
        finally {
            running = false;
        }
    }

}
