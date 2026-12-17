package de.dronemod.scripting.controller;

import de.dronemod.entity.DroneEntity;
import de.dronemod.scripting.lexer.Lexer;
import de.dronemod.scripting.lexer.Token;
import de.dronemod.scripting.parser.Parser;
import de.dronemod.scripting.parser.ast.Statement;
import de.dronemod.scripting.runtime.Interpreter;
import de.dronemod.scripting.runtime.InterpreterState;
import de.dronemod.scripting.runtime.RuntimeException;

import java.util.List;

public class DroneScriptController {

    private final DroneEntity drone;
    private final Interpreter interpreter;
    private static final int ACTION_INTERVAL = 5;
    private int tickCounter;
    private boolean running;

    public DroneScriptController(DroneEntity drone) {
        this.drone = drone;
        this.interpreter = new Interpreter(drone);
        this.running = false;
    }

    public void startScript(String source) {
        if (running) {
            return;
        }

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();

        Parser parser = new Parser(tokens);
        List<Statement> statements = parser.parse();

        interpreter.interpret(statements);

        tickCounter = 0;
        running = true;
    }

    public void tick() {
        if (!running) {
            return;
        }

        // Wait until the action interval has passed
        if (interpreter.getState() == InterpreterState.PAUSED) {
            tickCounter++;

            if (tickCounter < ACTION_INTERVAL) {
                return;
            }

            tickCounter = 0;
            interpreter.resume();
        }

        // Execute statements until the interpreter pauses or finishes
        try {
            while (interpreter.getState() == InterpreterState.READY
                    || interpreter.getState() == InterpreterState.RUNNING) {

                interpreter.executeNext();

                if (interpreter.getState() == InterpreterState.PAUSED) {
                    return;
                }

                if (interpreter.getState() == InterpreterState.FINISHED) {
                    running = false;
                    return;
                }
            }
        } catch (RuntimeException exception) {
            System.err.println(
                    "Drone script stopped: " + exception.getMessage()
                            + " (Line " + exception.getLine()
                            + ", Column " + exception.getColumn() + ")"
            );
            running = false;
            interpreter.stop();
        }
    }

}
