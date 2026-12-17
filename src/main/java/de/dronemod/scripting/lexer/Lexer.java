package de.dronemod.scripting.lexer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Stack;

public class Lexer {

    private final String source;
    private int position;
    private char currentChar;
    private boolean atLineStart = true;
    private int line = 1;
    private int column = 1;
    private int tokenStartColumn;

    private final Stack<Integer> indentStack = new Stack<>();
    private final List<Token> tokens = new ArrayList<>();
    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();

    static {
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("for", TokenType.FOR);
        KEYWORDS.put("while", TokenType.WHILE);
        KEYWORDS.put("in", TokenType.IN);
        KEYWORDS.put("break", TokenType.BREAK);
        KEYWORDS.put("continue", TokenType.CONTINUE);
        KEYWORDS.put("True", TokenType.TRUE);
        KEYWORDS.put("False", TokenType.FALSE);
        KEYWORDS.put("and", TokenType.AND);
        KEYWORDS.put("or", TokenType.OR);
        KEYWORDS.put("not", TokenType.NOT);
    }

    public Lexer(String source) {
        this.source = Objects.requireNonNull(source).replace("\r\n", "\n");
        position = 0;
        if (this.source.isEmpty()) {
            currentChar = '\0';
        }
        else {
            currentChar = this.source.charAt(position);
        }
        indentStack.push(0);
    }

    public List<Token> tokenize() {
        while (currentChar != '\0') {

            if (atLineStart) {
                handleIndentation();

                if (currentChar == '\0') {
                    break;
                }

                atLineStart = false;
            }

            if (Character.isDigit(currentChar)) {
                tokens.add(readNumber());
                continue;
            }

            if (Character.isLetter(currentChar) || currentChar == '_') {
                tokens.add(readIdentifier());
                continue;
            }

            if (currentChar == '"' || currentChar == '\'') {
                tokens.add(readString());
                continue;
            }

            switch (currentChar) {
                case '+':
                    tokens.add(readPlus());
                    break;

                case '-':
                    tokens.add(readMinus());
                    break;
                case '*':
                    tokens.add(readMultiply());
                    break;
                case '/':
                    tokens.add(readDivide());
                    break;
                case '%':
                    tokens.add(readModulo());
                    break;
                case '=':
                    tokens.add(readEquals());
                    break;
                case '!':
                    tokens.add(readNotEquals());
                    break;
                case '>':
                    tokens.add(readGreater());
                    break;
                case '<':
                    tokens.add(readLess());
                    break;
                case '(':
                    tokens.add(readLeftParen());
                    break;
                case ')':
                    tokens.add(readRightParen());
                    break;
                case ':':
                    tokens.add(readColon());
                    break;
                case ',':
                    tokens.add(readComma());
                    break;
                case '.':
                    tokens.add(readDot());
                    break;
                case ' ':
                case '\t':
                    advance();
                    break;

                case '\n':
                    tokens.add(readNewline());
                    break;

                case '#':
                    skipComment();
                    break;

                default:
                    throw new LexerException("Unexpected character: " + currentChar, line, column);
            }

        }

        while (indentStack.peek() > 0) {
            indentStack.pop();
            tokenStartColumn = 1;
            tokens.add(createToken(TokenType.DEDENT, ""));
        }

        tokenStartColumn = column;
        tokens.add(createToken(TokenType.EOF, ""));
        return tokens;
    }

    private void advance() {
        position += 1;
        column++;

        if (position < source.length()) {
            currentChar = source.charAt(position);
        }
        else {
            currentChar = '\0';
        }
    }

    private Token readIdentifier() {
        tokenStartColumn = column;
        StringBuilder builder = new StringBuilder();

        while (Character.isLetter(currentChar) || currentChar == '_' || Character.isDigit(currentChar)) {
            builder.append(currentChar);
            advance();
        }

        String tokenString = builder.toString();
        TokenType type = KEYWORDS.get(tokenString);

        if (type == null) {
            type = TokenType.IDENTIFIER;
        }

        return createToken(type, tokenString);
    }

    private Token readNumber() {
        tokenStartColumn = column;
        TokenType type = TokenType.INTEGER;
        StringBuilder builder = new StringBuilder();

        while (Character.isDigit(currentChar)) {
            builder.append(currentChar);
            advance();
        }

        if (currentChar == '.') {
            type = TokenType.FLOAT;
            builder.append(currentChar);
            advance();

            if (!Character.isDigit(currentChar)) {
                throw new LexerException("Invalid number", line, column);
            }

            while (Character.isDigit(currentChar)) {
                builder.append(currentChar);
                advance();
            }

            if (currentChar == '.') {
                throw new LexerException("Invalid number", line, column);
            }
        }

        return createToken(type, builder.toString());
    }

    private Token readString() {
        tokenStartColumn = column;
        StringBuilder builder = new StringBuilder();
        char quote = currentChar;

        advance();

        while (currentChar != quote && currentChar != '\0') {
            if (currentChar == '\n') {
                throw new LexerException("String cannot contain newline", line, column);
            }

            builder.append(currentChar);
            advance();
        }

        if (currentChar != quote) {
            throw new LexerException("Unterminated string", line, column);
        }

        advance();

        return createToken(TokenType.STRING, builder.toString());
    }

    private char peek() {
        if (position + 1 < source.length()) {
            return source.charAt(position + 1);
        }

        return '\0';
    }

    private Token singleCharToken(TokenType type) {
        tokenStartColumn = column;
        char value = currentChar;
        advance();
        return createToken(type, String.valueOf(value));
    }

    private Token readEquals() {
        tokenStartColumn = column;
        if (peek() == '=') {
            advance();
            advance();
            return createToken(TokenType.EQUALS, "==");
        }
        else {
            return singleCharToken(TokenType.ASSIGN);
        }
    }

    private Token readNotEquals() {
        tokenStartColumn = column;
        if (peek() == '=') {
            advance();
            advance();
            return createToken(TokenType.NOT_EQUALS, "!=");
        }
        else {
            throw new LexerException("Unexpected character '!'", line, column);
        }
    }

    private Token readGreater() {
        tokenStartColumn = column;
        if (peek() == '=') {
            advance();
            advance();
            return createToken(TokenType.GREATER_EQUAL, ">=");
        }
        else {
            return singleCharToken(TokenType.GREATER);
        }
    }

    private Token readLess() {
        tokenStartColumn = column;
        if (peek() == '=') {
            advance();
            advance();
            return createToken(TokenType.LESS_EQUAL, "<=");
        }
        else {
            return singleCharToken(TokenType.LESS);
        }
    }

    private Token readMultiply() {
        tokenStartColumn = column;
        if (peek() == '*') {
            advance();
            advance();
            return createToken(TokenType.POWER, "**");
        }
        else if (peek() == '=') {
            advance();
            advance();
            return createToken(TokenType.MULTIPLY_ASSIGN, "*=");
        }
        else {
            return singleCharToken(TokenType.MULTIPLY);
        }
    }

    private Token readDivide() {
        tokenStartColumn = column;
        if (peek() == '/') {
            throw new LexerException("Floor division '//' is not supported", line, column);
        }
        else if (peek() == '=') {
            advance();
            advance();
            return createToken(TokenType.DIVIDE_ASSIGN, "/=");
        }
        else {
            return singleCharToken(TokenType.DIVIDE);
        }
    }

    private Token readPlus() {
        tokenStartColumn = column;
        if (peek() == '=') {
            advance();
            advance();
            return createToken(TokenType.PLUS_ASSIGN, "+=");
        }
        else {
            return singleCharToken(TokenType.PLUS);
        }
    }

    private Token readMinus() {
        tokenStartColumn = column;
        if (peek() == '=') {
            advance();
            advance();
            return createToken(TokenType.MINUS_ASSIGN, "-=");
        }
        else {
            return singleCharToken(TokenType.MINUS);
        }
    }

    private Token readModulo() {
        return singleCharToken(TokenType.MODULO);
    }

    private Token readLeftParen() {
        return singleCharToken(TokenType.LEFT_PAREN);
    }

    private Token readRightParen() {
        return singleCharToken(TokenType.RIGHT_PAREN);
    }

    private Token readColon() {
        return singleCharToken(TokenType.COLON);
    }

    private Token readComma() {
        return singleCharToken(TokenType.COMMA);
    }

    private Token readDot() {
        return singleCharToken(TokenType.DOT);
    }

    private void skipComment() {
        while (currentChar != '\0' && currentChar != '\n') {
            advance();
        }
    }

    private Token readNewline() {
        tokenStartColumn = column;
        Token token = createToken(TokenType.NEWLINE, "\n");

        advance();
        line++;
        column = 1;

        atLineStart = true;

        return token;
    }

    private void handleIndentation() {
        int currentIndentation = indentStack.peek();
        int indentation = 0;

        while (currentChar == ' ' || currentChar == '\t') {
            if (currentChar == '\t') {
                indentation += 4;
            } else {
                indentation++;
            }
        
            advance();
        }

        if (currentChar == '\n' || currentChar == '\0' || currentChar == '#') {
            return;
        }

        if (indentation % 4 != 0) {
            throw new LexerException("Invalid indentation", line, column);
        }

        if (indentation > currentIndentation) {
            indentStack.push(indentation);
            tokenStartColumn = 1;
            tokens.add(createToken(TokenType.INDENT, ""));
        }
        else if (indentation < currentIndentation) {
            while (indentation < indentStack.peek()) {
                indentStack.pop();
                tokenStartColumn = 1;
                tokens.add(createToken(TokenType.DEDENT, ""));
            }
        }

        if (indentation != indentStack.peek()) {
            throw new LexerException("Invalid indentation", line, column);
        }

    }

    private Token createToken(TokenType type, String value) {
        return new Token(type, value, line, tokenStartColumn);
    }
}
