package de.dronemod.scripting.runtime;

import de.dronemod.scripting.parser.ast.BlockStatement;

import java.util.List;
import java.util.Objects;

public class ForFrame {

    private final String variableName;
    private final List<?> values;
    private final BlockStatement body;
    private int currentIndex;

    public ForFrame(String variableName, List<?> values, BlockStatement body) {
        this.variableName = Objects.requireNonNull(variableName);
        this.values = Objects.requireNonNull(values);
        this.body = Objects.requireNonNull(body);
        currentIndex = 0;
    }

    public void advance() {
        currentIndex++;
    }

    public String getVariableName() {
        return variableName;
    }

    public List<?> getValues() {
        return values;
    }

    public BlockStatement getBody() {
        return body;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

}
