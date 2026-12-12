package de.dronemod.scripting.runtime;

import de.dronemod.scripting.parser.ast.BlockStatement;
import de.dronemod.scripting.parser.ast.Expression;

import java.util.Objects;

public class WhileFrame {

    private final Expression condition;
    private final BlockStatement body;
    private boolean conditionChecked;

    public WhileFrame(Expression condition, BlockStatement body) {
        this.condition = Objects.requireNonNull(condition);
        this.body = Objects.requireNonNull(body);
    }

    public Expression getCondition() {
        return condition;
    }

    public BlockStatement getBody() {
        return body;
    }

    public void setConditionChecked(boolean conditionChecked) {
        this.conditionChecked = conditionChecked;
    }

    public boolean isConditionChecked() {
        return conditionChecked;
    }

}
