package de.dronemod.scripting.runtime;

import de.dronemod.entity.DroneEntity;
import de.dronemod.scripting.parser.ast.*;
import de.dronemod.scripting.lexer.TokenType;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ArrayDeque;
import java.util.Deque;

public class Interpreter {

    private static final int MAX_EXECUTION_STEPS = 10_000;

    private Environment environment;
    private final Deque<Object> executionStack = new ArrayDeque<>();
    private InterpreterState state = InterpreterState.READY;
    private final DroneEntity drone;
    private int executionSteps;

    public Interpreter(DroneEntity drone) {
        this.drone = drone;
    }

    public Interpreter() {
        this.drone = null;
    }

    public void interpret(List<Statement> statements) {
        executionSteps = 0;
        environment = new Environment();
        executionStack.clear();

        executionStack.push(new ExecutionFrame(statements));

        state = InterpreterState.READY;
    }

    private ExecutionResult execute(Statement statement) {
        if (statement instanceof AssignmentStatement assignmentStatement) {
            Object value = evaluate(assignmentStatement.getValue());

            if (environment.contains(assignmentStatement.getName())) {
                environment.assign(assignmentStatement.getName(), value);
            }
            else {
                environment.define(assignmentStatement.getName(), value);
            }
        }
        else if (statement instanceof BlockStatement blockStatement) {
            executionStack.push(
                    new ExecutionFrame(blockStatement.getStatements())
            );
        }
        else if (statement instanceof IfStatement ifStatement) {
            Object condition = evaluate(ifStatement.getCondition());
            if (!(condition instanceof Boolean)) {
                throw new RuntimeException(
                        "If condition must be a boolean",
                        ifStatement.getLine(),
                        ifStatement.getColumn()
                );
            }
            if ((Boolean) condition) {
                execute(ifStatement.getThenBlock());
            }
            else if (ifStatement.getElseBlock() != null) {
                execute(ifStatement.getElseBlock());
            }
        }
        else if (statement instanceof WhileStatement whileStatement) {
            executionStack.push(
                    new WhileFrame(
                            whileStatement.getCondition(),
                            whileStatement.getBody()
                    )
            );
        }
        else if (statement instanceof ForStatement forStatement) {
            Object iterable = evaluate(forStatement.getIterable());

            if (!(iterable instanceof List<?> list)) {
                throw new RuntimeException(
                        "For loop iterable must be a list",
                        forStatement.getLine(),
                        forStatement.getColumn()
                );
            }

            executionStack.push(
                    new ForFrame(
                            forStatement.getVariable().getName(),
                            list,
                            forStatement.getBody()
                    )
            );
        }
        else if (statement instanceof ExpressionStatement expressionStatement) {
            Expression expression = expressionStatement.getExpression();

            if (expression instanceof CallExpression callExpression) {
                return executeFunction(callExpression);
            }

            evaluate(expression);
        }
        else if (statement instanceof CompoundAssignmentStatement compoundAssignmentStatement) {
            String variableName = compoundAssignmentStatement.getName();
            Object currentValue = evaluate(new VariableExpression(
                    variableName,
                    compoundAssignmentStatement.getLine(),
                    compoundAssignmentStatement.getColumn()
            ));

            LiteralExpression variableValue = new LiteralExpression(
                    currentValue,
                    compoundAssignmentStatement.getLine(),
                    compoundAssignmentStatement.getColumn()
            );
            TokenType operator = switch (compoundAssignmentStatement.getOperator()) {
                case PLUS_ASSIGN -> TokenType.PLUS;
                case MINUS_ASSIGN -> TokenType.MINUS;
                case MULTIPLY_ASSIGN -> TokenType.MULTIPLY;
                case DIVIDE_ASSIGN -> TokenType.DIVIDE;
                default -> throw new RuntimeException(
                        "Unsupported compound operator",
                        compoundAssignmentStatement.getLine(),
                        compoundAssignmentStatement.getColumn()
                );
            };
            Expression secondValue = compoundAssignmentStatement.getValue();
            Object result = evaluate(new BinaryExpression(
                    variableValue,
                    operator,
                    secondValue,
                    compoundAssignmentStatement.getLine(),
                    compoundAssignmentStatement.getColumn()
            ));

            environment.assign(variableName, result);
        }
        else if (statement instanceof BreakStatement breakStatement) {
            if (!isInsideLoop()) {
                throw new RuntimeException(
                        "break can only be used inside a loop",
                        breakStatement.getLine(),
                        breakStatement.getColumn()
                );
            }

            breakLoop();
        }
        else if (statement instanceof ContinueStatement continueStatement) {
            if (!isInsideLoop()) {
                throw new RuntimeException(
                        "continue can only be used inside a loop",
                        continueStatement.getLine(),
                        continueStatement.getColumn()
                );
            }

            continueLoop();
        }
        return ExecutionResult.CONTINUE;
    }

    private Object evaluate(Expression expression) {
        if (expression instanceof LiteralExpression literalExpression) {
            return literalExpression.getValue();
        }
        else if (expression instanceof VariableExpression variableExpression) {
            try {
                return environment.get(variableExpression.getName());
            } catch (RuntimeException exception) {
                if (exception.hasPosition()) {
                    throw exception;
                }

                throw new RuntimeException(
                        exception.getMessage(),
                        variableExpression.getLine(),
                        variableExpression.getColumn()
                );
            }
        }
        else if (expression instanceof BinaryExpression binaryExpression) {

            try {
                Object left = evaluate(binaryExpression.getLeft());

                if (binaryExpression.getOperator() == TokenType.AND
                        && Boolean.FALSE.equals(left)) {
                    return false;
                }

                if (binaryExpression.getOperator() == TokenType.OR
                        && Boolean.TRUE.equals(left)) {
                    return true;
                }

                Object right = evaluate(binaryExpression.getRight());
                boolean bothIntegers = left instanceof Integer && right instanceof Integer;
                switch (binaryExpression.getOperator()) {
                    case PLUS:
                        if (left instanceof String && right instanceof String) {
                            return (String) left + (String) right;
                        }
                        checkNumberOperands(left, right, binaryExpression);
                        if (bothIntegers) {
                            return ((Integer) left) + ((Integer) right);
                        }
                        return ((Number) left).doubleValue() + ((Number) right).doubleValue();
                    case MINUS:
                        checkNumberOperands(left, right, binaryExpression);
                        if (bothIntegers) {
                            return ((Integer) left) - ((Integer) right);
                        }
                        return ((Number) left).doubleValue() - ((Number) right).doubleValue();
                    case MULTIPLY:
                        checkNumberOperands(left, right, binaryExpression);
                        if (bothIntegers) {
                            return ((Integer) left) * ((Integer) right);
                        }
                        return ((Number) left).doubleValue() * ((Number) right).doubleValue();
                    case DIVIDE:
                        checkNumberOperands(left, right, binaryExpression);
                        if (((Number) right).doubleValue() == 0.0) {
                            throw new RuntimeException("Division by zero");
                        }
                        return ((Number) left).doubleValue() / ((Number) right).doubleValue();
                    case MODULO:
                        checkNumberOperands(left, right, binaryExpression);
                        if (((Number) right).doubleValue() == 0.0) {
                            throw new RuntimeException("Division by zero");
                        }
                        if (bothIntegers) {
                            return ((Integer) left) % ((Integer) right);
                        }
                        return ((Number) left).doubleValue() % ((Number) right).doubleValue();
                    case POWER:
                        checkNumberOperands(left, right, binaryExpression);
                        double result = Math.pow(
                                ((Number) left).doubleValue(),
                                ((Number) right).doubleValue()
                        );

                        if (bothIntegers && result == Math.floor(result)) {
                            return (int) result;
                        }

                        return result;
                    case EQUALS:
                        return Objects.equals(left, right);
                    case NOT_EQUALS:
                        return !Objects.equals(left, right);
                    case GREATER:
                        checkNumberOperands(left, right, binaryExpression);
                        return ((Number) left).doubleValue() > ((Number) right).doubleValue();
                    case LESS:
                        checkNumberOperands(left, right, binaryExpression);
                        return ((Number) left).doubleValue() < ((Number) right).doubleValue();

                    case GREATER_EQUAL:
                        checkNumberOperands(left, right, binaryExpression);
                        return ((Number) left).doubleValue() >= ((Number) right).doubleValue();

                    case LESS_EQUAL:
                        checkNumberOperands(left, right, binaryExpression);
                        return ((Number) left).doubleValue() <= ((Number) right).doubleValue();
                    case AND:
                        checkBooleanOperands(left, right, binaryExpression);
                        return (boolean) left && (boolean) right;
                    case OR:
                        checkBooleanOperands(left, right, binaryExpression);
                        return (boolean) left || (boolean) right;
                    default:
                        throw new RuntimeException("Unsupported binary operator");
                }
            } catch (RuntimeException exception) {
                if (exception.hasPosition()) {
                    throw exception;
                }

                throw new RuntimeException(
                        exception.getMessage(),
                        binaryExpression.getLine(),
                        binaryExpression.getColumn()
                );
            }
        }
        else if (expression instanceof UnaryExpression unaryExpression) {
            try {
                Object operand = evaluate(unaryExpression.getOperand());

                switch (unaryExpression.getOperator()) {
                    case MINUS:
                        if (operand instanceof Integer) {
                            return -(Integer) operand;
                        }
                        if (operand instanceof Double) {
                            return -((Double) operand);
                        }
                        throw new RuntimeException("Operand must be a number");

                    case NOT:
                        if (operand instanceof Boolean) {
                            return !(Boolean) operand;
                        }
                        throw new RuntimeException("Operand must be a boolean");

                    default:
                        throw new RuntimeException("Unsupported unary operator");
                }
            } catch (RuntimeException exception) {
                if (exception.hasPosition()) {
                    throw exception;
                }

                throw new RuntimeException(
                        exception.getMessage(),
                        unaryExpression.getLine(),
                        unaryExpression.getColumn()
                );
            }
        }
        else if (expression instanceof CallExpression callExpression) {
            Expression callee = callExpression.getCallee();

            if (callee instanceof VariableExpression variableExpression) {
                String functionName = variableExpression.getName();

                if (functionName.equals("range")) {
                    int argumentCount = callExpression.getArguments().size();
                    if (callExpression.getArguments().isEmpty() || argumentCount > 3) {
                        throw new RuntimeException(
                                "Expected one to three arguments",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }
                    int start = 0;
                    int stop;
                    int step = 1;

                    if (argumentCount == 1) {
                        stop = getIntegerArgument(callExpression, 0);
                    }
                    else if (argumentCount == 2) {
                        start = getIntegerArgument(callExpression, 0);
                        stop = getIntegerArgument(callExpression, 1);
                    }
                    else {
                        start = getIntegerArgument(callExpression, 0);
                        stop = getIntegerArgument(callExpression, 1);
                        step = getIntegerArgument(callExpression, 2);
                    }
                    if (step == 0) {
                        Expression stepArgument = callExpression.getArguments().get(2);

                        throw new RuntimeException(
                                "range() step cannot be zero",
                                stepArgument.getLine(),
                                stepArgument.getColumn()
                        );
                    }
                    List<Integer> iterable = new ArrayList<>();

                    for (int count = start;
                         step > 0 ? count < stop : count > stop;
                         count += step) {
                        iterable.add(count);
                    }

                    return iterable;
                }
                else if (functionName.equals("get_block")) {
                    if (!callExpression.getArguments().isEmpty()) {
                        throw new RuntimeException(
                                "Expected no arguments",
                                callExpression.getLine(),
                                callExpression.getColumn());
                    }

                    return drone.level().getBlockState(
                            drone.blockPosition().below()
                    ).getBlock();
                }
                else if (functionName.equals("get_x")) {
                    if (!callExpression.getArguments().isEmpty()) {
                        throw new RuntimeException(
                                "Expected no arguments",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }

                    return drone.blockPosition().getX();
                }
                else if (functionName.equals("get_y")) {
                    if (!callExpression.getArguments().isEmpty()) {
                        throw new RuntimeException(
                                "Expected no arguments",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }

                    return drone.blockPosition().getY();
                }
                else if (functionName.equals("get_z")) {
                    if (!callExpression.getArguments().isEmpty()) {
                        throw new RuntimeException(
                                "Expected no arguments",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }

                    return drone.blockPosition().getZ();
                }
                else if (functionName.equals("get_item_count")) {
                    if (callExpression.getArguments().size() != 1) {
                        throw new RuntimeException(
                                "Expected one argument",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }

                    Object argument = evaluate(callExpression.getArguments().getFirst());

                    if (!(argument instanceof Item item)) {
                        throw new RuntimeException(
                                "Expected an item",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }

                    int count = 0;

                    for (int i = 0; i < drone.getInventory().getContainerSize(); i++) {
                        ItemStack stack = drone.getInventory().getItem(i);

                        if (stack.is(item)) {
                            count += stack.getCount();
                        }
                    }

                    return count;
                }
                else {
                    throw new RuntimeException(
                            "Unknown function: " + functionName,
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }
            }
        }
        else if (expression instanceof MemberExpression memberExpression) {
            return evaluateMember(memberExpression);
        }
        throw new RuntimeException(
                "Unsupported expression",
                expression.getLine(),
                expression.getColumn()
        );
    }

    private void checkNumberOperands(Object left, Object right, BinaryExpression expression) {
        if (!(left instanceof Number) || !(right instanceof Number)) {
            throw new RuntimeException(
                    "Operands must be numbers",
                    expression.getLine(),
                    expression.getColumn()
            );
        }
    }

    private void checkBooleanOperands(Object left, Object right, BinaryExpression expression) {
        if (!(left instanceof Boolean) || !(right instanceof Boolean)) {
            throw new RuntimeException("Operands must be booleans",
                    expression.getLine(),
                    expression.getColumn());
        }
    }

    private int getIntegerArgument(CallExpression callExpression, int index) {
        Expression argument = callExpression.getArguments().get(index);
        Object value = evaluate(argument);

        if (!(value instanceof Integer integer)) {
            throw new RuntimeException(
                    "range() arguments must be integers",
                    argument.getLine(),
                    argument.getColumn()
            );
        }

        return integer;
    }

    public Object getVariable(String name) {
        return environment.get(name);
    }

    public Map<String, Object> getVariables() {
        return environment.getVariables();
    }

    public boolean executeNext() {

        if (state == InterpreterState.PAUSED) {
            return false;
        }

        if (state == InterpreterState.FINISHED) {
            return false;
        }

        if (state == InterpreterState.READY) {
            state = InterpreterState.RUNNING;
        }

        if (executionStack.isEmpty()) {
            state = InterpreterState.FINISHED;
            return false;
        }

        Object frame = executionStack.peek();

        if (frame instanceof ExecutionFrame executionFrame) {
            ExecutionResult result = executeFrame(executionFrame);

            if (result == ExecutionResult.PAUSE) {
                pause();
                return false;
            }
        }
        else if (frame instanceof WhileFrame whileFrame) {
            executeWhileFrame(whileFrame);
        }
        else if (frame instanceof ForFrame forFrame) {
            executeForFrame(forFrame);
        }

        if (executionStack.isEmpty()) {
            state = InterpreterState.FINISHED;
            return false;
        }

        executionSteps++;

        if (executionSteps > MAX_EXECUTION_STEPS) {
            throw new RuntimeException("Maximum execution steps exceeded");
        }

        return true;
    }

    private ExecutionResult executeFrame(ExecutionFrame frame) {

        if (frame.getCurrentIndex() >= frame.getStatements().size()) {
            executionStack.pop();
            return ExecutionResult.CONTINUE;
        }

        Statement statement = frame.getStatements().get(frame.getCurrentIndex());
        frame.advance();

        return execute(statement);
    }

    private void executeWhileFrame(WhileFrame frame) {

        Object condition = evaluate(frame.getCondition());

        if (!(condition instanceof Boolean)) {
            throw new RuntimeException("While condition must be a boolean");
        }

        if ((Boolean) condition) {
            executionStack.push(
                    new ExecutionFrame(frame.getBody().getStatements())
            );
        }
        else {
            executionStack.pop();
        }
    }

    private void executeForFrame(ForFrame frame) {

        if (frame.getCurrentIndex() >= frame.getValues().size()) {
            executionStack.pop();
            return;
        }

        Object value = frame.getValues().get(frame.getCurrentIndex());

        if (environment.contains(frame.getVariableName())) {
            environment.assign(frame.getVariableName(), value);
        }
        else {
            environment.define(frame.getVariableName(), value);
        }

        frame.advance();

        executionStack.push(
                new ExecutionFrame(frame.getBody().getStatements())
        );
    }

    private void removeCurrentFrame() {
        executionStack.pop();
    }

    private void breakLoop() {
        while (!executionStack.isEmpty()
                && !(executionStack.peek() instanceof WhileFrame)
                && !(executionStack.peek() instanceof ForFrame)) {

            removeCurrentFrame();
        }

        if (!executionStack.isEmpty()) {
            removeCurrentFrame();
        }
    }

    private boolean isInsideLoop() {
        for (Object frame : executionStack) {
            if (frame instanceof WhileFrame || frame instanceof ForFrame) {
                return true;
            }
        }

        return false;
    }

    private void continueLoop() {
        while (!executionStack.isEmpty()
                && !(executionStack.peek() instanceof WhileFrame)
                && !(executionStack.peek() instanceof ForFrame)) {

            removeCurrentFrame();
        }
    }

    public InterpreterState getState() {
        return state;
    }

    public void pause() {
        if (state == InterpreterState.RUNNING) {
            state = InterpreterState.PAUSED;
        }
    }

    public void resume() {
        if (state == InterpreterState.PAUSED) {
            state = InterpreterState.RUNNING;
        }
    }

    private ExecutionResult executeFunction(CallExpression callExpression) {
        Expression callee = callExpression.getCallee();

        if (callee instanceof VariableExpression variableExpression) {
            String functionName = variableExpression.getName();

            if (functionName.equals("print")) {
                if (callExpression.getArguments().size() != 1) {
                    throw new RuntimeException(
                            "Expected one argument",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                Object value = evaluate(callExpression.getArguments().getFirst());

                if (!(drone.level() instanceof ServerLevel serverLevel)) {
                    throw new RuntimeException(
                            "Print can only be executed on the server",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                for (ServerPlayer serverPlayer : serverLevel.players()) {
                    serverPlayer.sendSystemMessage(
                            Component.literal(String.valueOf(value))
                    );
                }

                return ExecutionResult.CONTINUE;
            }
            if (functionName.equals("move")) {
                if (callExpression.getArguments().size() != 1) {
                    throw new RuntimeException(
                            "Expected one argument",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                Object argument = evaluate(callExpression.getArguments().getFirst());

                if (!(argument instanceof Direction direction)) {
                    throw new RuntimeException(
                            "move() expects a direction",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                boolean moved = drone.moveOneBlock(direction);

                return ExecutionResult.PAUSE;
            }
            if (functionName.equals("mine")) {
                if (!callExpression.getArguments().isEmpty()) {
                    throw new RuntimeException(
                            "Expected no arguments",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                if (!(drone.level() instanceof ServerLevel serverLevel)) {
                    throw new RuntimeException(
                            "Mining can only be executed on the server",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                drone.mineBlock(serverLevel);

                return ExecutionResult.PAUSE;
            }
            if (functionName.equals("place")) {
                if (callExpression.getArguments().size() > 1) {
                    throw new RuntimeException(
                            "Expected zero or one argument",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                if (!(drone.level() instanceof ServerLevel serverLevel)) {
                    throw new RuntimeException(
                            "Cannot place block outside ServerLevel",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                if (callExpression.getArguments().isEmpty()) {
                    drone.placeBlock(serverLevel);
                } else {
                    Object argument = evaluate(callExpression.getArguments().getFirst());

                    if (!(argument instanceof Block block)) {
                        throw new RuntimeException(
                                "Expected a block",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }

                    drone.placeBlock(serverLevel, block);
                }

                return ExecutionResult.PAUSE;
            }
            if (functionName.equals("take_item")) {
                if (callExpression.getArguments().isEmpty()
                        || callExpression.getArguments().size() > 2) {
                    throw new RuntimeException(
                            "Expected one or two arguments",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                Object itemArgument = evaluate(callExpression.getArguments().getFirst());

                if (!(itemArgument instanceof Item item)) {
                    throw new RuntimeException(
                            "Expected an item",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                if (!(drone.level() instanceof ServerLevel serverLevel)) {
                    throw new RuntimeException(
                            "Cannot access container outside ServerLevel",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                if (callExpression.getArguments().size() == 1) {
                    drone.takeItem(serverLevel, item);
                } else {
                    int amount = getIntegerArgument(callExpression, 1);

                    if (amount <= 0) {
                        throw new RuntimeException(
                                "Amount must be greater than zero",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }

                    drone.takeItem(serverLevel, item, amount);
                }

                return ExecutionResult.PAUSE;
            }
            if (functionName.equals("store_item")) {
                if (callExpression.getArguments().isEmpty()
                        || callExpression.getArguments().size() > 2) {
                    throw new RuntimeException(
                            "Expected one or two arguments",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                Object itemArgument = evaluate(callExpression.getArguments().getFirst());

                if (!(itemArgument instanceof Item item)) {
                    throw new RuntimeException(
                            "Expected an item",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                if (!(drone.level() instanceof ServerLevel serverLevel)) {
                    throw new RuntimeException(
                            "Cannot access container outside ServerLevel",
                            callExpression.getLine(),
                            callExpression.getColumn()
                    );
                }

                if (callExpression.getArguments().size() == 1) {
                    drone.storeItem(serverLevel, item);
                } else {
                    int amount = getIntegerArgument(callExpression, 1);

                    if (amount <= 0) {
                        throw new RuntimeException(
                                "Amount must be greater than zero",
                                callExpression.getLine(),
                                callExpression.getColumn()
                        );
                    }

                    drone.storeItem(serverLevel, item, amount);
                }

                return ExecutionResult.PAUSE;
            }
        }

        throw new RuntimeException(
                "Unknown function",
                callExpression.getLine(),
                callExpression.getColumn()
        );
    }

    private Object evaluateMember(MemberExpression expression) {
        Expression object = expression.getObject();

        if (object instanceof VariableExpression variableExpression) {
            String namespace = variableExpression.getName();
            String member = expression.getMember();

            if (namespace.equals("Direction")) {
                return switch (member) {
                    case "north" -> Direction.NORTH;
                    case "south" -> Direction.SOUTH;
                    case "east" -> Direction.EAST;
                    case "west" -> Direction.WEST;
                    case "up" -> Direction.UP;
                    case "down" -> Direction.DOWN;
                    default -> throw new RuntimeException(
                            "Unknown direction: " + member,
                            expression.getLine(),
                            expression.getColumn()
                    );
                };
            }

            if (namespace.equals("Block")) {
                Identifier identifier = Identifier.withDefaultNamespace(member);

                if (!BuiltInRegistries.BLOCK.containsKey(identifier)) {
                    throw new RuntimeException(
                            "Unknown block: " + member,
                            expression.getLine(),
                            expression.getColumn()
                    );
                }

                return BuiltInRegistries.BLOCK.getValue(identifier);
            }

            if (namespace.equals("Item")) {
                Identifier identifier = Identifier.withDefaultNamespace(member);

                if (!BuiltInRegistries.ITEM.containsKey(identifier)) {
                    throw new RuntimeException(
                            "Unknown item: " + member,
                            expression.getLine(),
                            expression.getColumn()
                    );
                }

                return BuiltInRegistries.ITEM.getValue(identifier);
            }
        }

        throw new RuntimeException(
                "Unknown member",
                expression.getLine(),
                expression.getColumn()
        );
    }

    public void stop() {
        executionStack.clear();
        state = InterpreterState.FINISHED;
    }

}