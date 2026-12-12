package de.dronemod.scripting.parser.ast;

import java.util.Objects;

public class WhileStatement extends Statement {

    private final Expression condition;
    private final BlockStatement body;

    public WhileStatement(Expression condition, BlockStatement body, int line, int column) {
        super(line, column);
        this.condition = Objects.requireNonNull(condition);
        this.body = Objects.requireNonNull(body);
    }

    public Expression getCondition() {
        return condition;
    }

    public BlockStatement getBody() {
        return body;
    }

}
