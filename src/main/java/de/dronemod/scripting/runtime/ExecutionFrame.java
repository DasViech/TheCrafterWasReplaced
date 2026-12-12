package de.dronemod.scripting.runtime;

import de.dronemod.scripting.parser.ast.Statement;

import java.util.List;
import java.util.Objects;

public class ExecutionFrame {

    private final List<Statement> statements;
    private int currentIndex;

    public ExecutionFrame(List<Statement> statements) {
        this.statements = Objects.requireNonNull(statements);
        this.currentIndex = 0;
    }

    public void advance() {
        currentIndex++;
    }

    public List<Statement> getStatements() {
        return statements;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

}
