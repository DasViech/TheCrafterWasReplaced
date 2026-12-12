package de.dronemod.scripting.parser.ast;

import de.dronemod.scripting.lexer.TokenType;

import java.util.Objects;

public class CompoundAssignmentStatement extends Statement {

    private final String name;
    private final TokenType operator;
    private final Expression value;

    public CompoundAssignmentStatement(String name, TokenType operator, Expression value, int line, int column) {
        super(line, column);
        this.name = Objects.requireNonNull(name);
        this.operator = Objects.requireNonNull(operator);
        this.value = Objects.requireNonNull(value);
    }

    public String getName() {
        return name;
    }

    public TokenType getOperator() {
        return operator;
    }

    public Expression getValue() {
        return value;
    }

}