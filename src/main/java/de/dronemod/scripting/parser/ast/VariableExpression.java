package de.dronemod.scripting.parser.ast;

import java.util.Objects;

public class VariableExpression extends Expression {

    private final String name;

    public VariableExpression(String name, int line, int column) {
        super(line, column);
        this.name = Objects.requireNonNull(name);
    }

    public String getName() {
        return name;
    }

}
