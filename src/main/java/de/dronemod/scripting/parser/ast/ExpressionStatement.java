package de.dronemod.scripting.parser.ast;

import java.util.Objects;

public class ExpressionStatement extends Statement {

    private final Expression expression;

    public ExpressionStatement(Expression expression, int line, int column) {
        super(line, column);
        this.expression = Objects.requireNonNull(expression);
    }

    public Expression getExpression() {
        return expression;
    }

}
