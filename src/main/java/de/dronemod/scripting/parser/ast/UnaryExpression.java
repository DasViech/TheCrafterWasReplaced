package de.dronemod.scripting.parser.ast;

import de.dronemod.scripting.lexer.TokenType;

import java.util.Objects;

public class UnaryExpression extends Expression {

    private final Expression operand;
    private final TokenType operator;

    public UnaryExpression(Expression operand, TokenType operator, int line, int column) {
        super(line, column);
        this.operand = Objects.requireNonNull(operand);
        this.operator = Objects.requireNonNull(operator);
    }

    public Expression getOperand() {
        return operand;
    }

    public TokenType getOperator() {
        return operator;
    }

}
