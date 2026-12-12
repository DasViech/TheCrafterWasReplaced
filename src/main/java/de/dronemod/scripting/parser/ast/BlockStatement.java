package de.dronemod.scripting.parser.ast;

import java.util.List;
import java.util.Objects;

public class BlockStatement extends Statement {
    private final List<Statement> statements;

    public BlockStatement(List<Statement> statements, int line, int column) {
        super(line, column);
        this.statements = List.copyOf(Objects.requireNonNull(statements));
    }

    public List<Statement> getStatements() {
        return statements;
    }

}
