package de.dronemod.scripting.parser.ast;

import java.util.Objects;

public class LiteralExpression extends Expression {

    private final Object value;

    public LiteralExpression(Object value, int line, int column) {
        super(line, column);
        this.value = Objects.requireNonNull(value);
    }

    public Object getValue() {
        return value;
    }

}
