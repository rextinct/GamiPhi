package lexer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Lexer {

    // Maximum identifier length allowed by GamiPhi.
    public static final int MAX_IDENTIFIER_LENGTH = 16;

    private static final String INC_DEC_ERROR =
            "Invalid increment/decrement: more than two '+' or '-' in a row (write '3++ +' with a space)";

    // Supported escape characters after a backslash in strings and
    // character literals. (ASSUMPTION - not in the official token list.)
    // Change this set if your language design uses different escapes.
    private static final Set<Character> VALID_ESCAPES =
            new HashSet<>(Arrays.asList('n', 't', 'r', '0', '\\', '\'', '"'));

    // ===== Lookup tables =====

    // Case-sensitive keywords.
    private static final Map<String, TokenType> KEYWORDS = new LinkedHashMap<>();

    // Case-sensitive reserved words.
    private static final Map<String, TokenType> RESERVED_WORDS = new LinkedHashMap<>();

    // Every operator and delimiter lexeme. Used by Pass 2 to validate symbols.
    private static final Map<String, TokenType> SYMBOLS = new LinkedHashMap<>();

    static {
        // Keywords
        KEYWORDS.put("Mark", TokenType.MARK_KW);
        KEYWORDS.put("Bool", TokenType.BOOL_DT);
        KEYWORDS.put("Char", TokenType.CHAR_DT);
        KEYWORDS.put("Double", TokenType.DOUBLE_DT);
        KEYWORDS.put("Float", TokenType.FLOAT_DT);
        KEYWORDS.put("Int", TokenType.INT_DT);
        KEYWORDS.put("String", TokenType.STRING_DT);
        KEYWORDS.put("True", TokenType.TRUE_KW);
        KEYWORDS.put("False", TokenType.FALSE_KW);
        KEYWORDS.put("For", TokenType.FOR_KW);
        KEYWORDS.put("Do", TokenType.DO_KW);
        KEYWORDS.put("While", TokenType.WHILE_KW);
        KEYWORDS.put("Break", TokenType.BREAK_KW);
        KEYWORDS.put("Continue", TokenType.CONTINUE_KW);
        KEYWORDS.put("If", TokenType.IF_KW);
        KEYWORDS.put("Else", TokenType.ELSE_KW);
        KEYWORDS.put("Print", TokenType.PRINT_KW);
        KEYWORDS.put("Write", TokenType.WRITE_KW);
        KEYWORDS.put("Return", TokenType.RETURN_KW);
        KEYWORDS.put("Switch", TokenType.SWITCH_KW);
        KEYWORDS.put("Case", TokenType.CASE_KW);

        // Reserved words
        RESERVED_WORDS.put("ENTITY", TokenType.ENTITY_RW);
        RESERVED_WORDS.put("COMP", TokenType.COMP_RW);
        RESERVED_WORDS.put("BEHAVIOR", TokenType.BEHAVIOR_RW);
        RESERVED_WORDS.put("USE", TokenType.USE_RW);
        RESERVED_WORDS.put("ADD", TokenType.ADD_RW);
        RESERVED_WORDS.put("SPAWN", TokenType.SPAWN_RW);
        RESERVED_WORDS.put("DESTROY", TokenType.DESTROY_RW);
        RESERVED_WORDS.put("RANK", TokenType.RANK_RW);
        RESERVED_WORDS.put("SPOTLIGHT", TokenType.SPOTLIGHT_RW);
        RESERVED_WORDS.put("SCENE", TokenType.SCENE_RW);
        RESERVED_WORDS.put("LOAD", TokenType.LOAD_RW);
        RESERVED_WORDS.put("KEEP", TokenType.KEEP_RW);
        RESERVED_WORDS.put("OVER", TokenType.OVER_RW);
        RESERVED_WORDS.put("BACK", TokenType.BACK_RW);
        RESERVED_WORDS.put("WHEN", TokenType.WHEN_RW);
        RESERVED_WORDS.put("TOUCH", TokenType.TOUCH_RW);
        RESERVED_WORDS.put("INPUT", TokenType.INPUT_RW);
        RESERVED_WORDS.put("TRIGGER", TokenType.TRIGGER_RW);
        RESERVED_WORDS.put("TRIGGER_ON", TokenType.TRIGGER_ON_RW);
        RESERVED_WORDS.put("AFTER", TokenType.AFTER_RW);
        RESERVED_WORDS.put("SECONDS", TokenType.SECONDS_RW);
        RESERVED_WORDS.put("WAIT", TokenType.WAIT_RW);
        RESERVED_WORDS.put("PAUSE", TokenType.PAUSE_RW);
        RESERVED_WORDS.put("RESUME", TokenType.RESUME_RW);
        RESERVED_WORDS.put("PARALLEL", TokenType.PARALLEL_RW);
        RESERVED_WORDS.put("SPAN", TokenType.SPAN_RW);
        RESERVED_WORDS.put("public", TokenType.PUBLIC_RW);
        RESERVED_WORDS.put("private", TokenType.PRIVATE_RW);
        RESERVED_WORDS.put("protected", TokenType.PROTECTED_RW);
        RESERVED_WORDS.put("void", TokenType.VOID_RW);
        RESERVED_WORDS.put("abstract", TokenType.ABSTRACT_RW);
        RESERVED_WORDS.put("class", TokenType.CLASS_RW);
        RESERVED_WORDS.put("enum", TokenType.ENUM_RW);
        RESERVED_WORDS.put("extends", TokenType.EXTENDS_RW);
        RESERVED_WORDS.put("implements", TokenType.IMPLEMENTS_RW);
        RESERVED_WORDS.put("interface", TokenType.INTERFACE_RW);
        RESERVED_WORDS.put("native", TokenType.NATIVE_RW);
        RESERVED_WORDS.put("static", TokenType.STATIC_RW);
        RESERVED_WORDS.put("new", TokenType.NEW_RW);
        RESERVED_WORDS.put("super", TokenType.SUPER_RW);
        RESERVED_WORDS.put("this", TokenType.THIS_RW);
        RESERVED_WORDS.put("assert", TokenType.ASSERT_RW);
        RESERVED_WORDS.put("catch", TokenType.CATCH_RW);
        RESERVED_WORDS.put("finally", TokenType.FINALLY_RW);
        RESERVED_WORDS.put("throw", TokenType.THROW_RW);
        RESERVED_WORDS.put("throws", TokenType.THROWS_RW);
        RESERVED_WORDS.put("try", TokenType.TRY_RW);
        RESERVED_WORDS.put("import", TokenType.IMPORT_RW);
        RESERVED_WORDS.put("package", TokenType.PACKAGE_RW);

        // Assignment operators
        SYMBOLS.put("=", TokenType.ASSIGN_OP);
        SYMBOLS.put("+=", TokenType.ADD_ASSIGN_OP);
        SYMBOLS.put("-=", TokenType.SUB_ASSIGN_OP);
        SYMBOLS.put("*=", TokenType.MUL_ASSIGN_OP);
        SYMBOLS.put("/=", TokenType.DIV_ASSIGN_OP);
        SYMBOLS.put("%=", TokenType.MOD_ASSIGN_OP);
        SYMBOLS.put("~=", TokenType.LIVE_ASSIGN_OP);
        // Arithmetic operators
        SYMBOLS.put("+", TokenType.ADD_OP);
        SYMBOLS.put("-", TokenType.SUB_OP);
        SYMBOLS.put("*", TokenType.MUL_OP);
        SYMBOLS.put("/", TokenType.DIV_OP);
        SYMBOLS.put("%", TokenType.MOD_OP);
        SYMBOLS.put("**", TokenType.EXP_OP);
        // Increment / decrement
        // Boolean operators
        SYMBOLS.put("!", TokenType.NOT_OP);
        SYMBOLS.put("&&", TokenType.AND_OP);
        SYMBOLS.put("||", TokenType.OR_OP);
        // Relational operators
        SYMBOLS.put("==", TokenType.EQ_OP);
        SYMBOLS.put("!=", TokenType.NEQ_OP);
        SYMBOLS.put("<", TokenType.LT_OP);
        SYMBOLS.put(">", TokenType.GT_OP);
        SYMBOLS.put("<=", TokenType.LTE_OP);
        SYMBOLS.put(">=", TokenType.GTE_OP);
        // Delimiters
        SYMBOLS.put(";", TokenType.EOS_DEL);
        SYMBOLS.put(",", TokenType.COMMA_DEL);
        SYMBOLS.put(".", TokenType.ACCESS_DEL);
        SYMBOLS.put("(", TokenType.OPEN_PAREN_DEL);
        SYMBOLS.put(")", TokenType.CLOSE_PAREN_DEL);
        SYMBOLS.put("[", TokenType.OPEN_LIST_DEL);
        SYMBOLS.put("]", TokenType.CLOSE_LIST_DEL);
        SYMBOLS.put("{", TokenType.OPEN_BLOCK_DEL);
        SYMBOLS.put("}", TokenType.CLOSE_BLOCK_DEL);
    }

    // ===== Lexical error record =====

    // One lexical error, shown in the error table.
    public static final class LexicalError {
        private final String lexeme;
        private final String description;
        private final int line;
        private final int column;

        public LexicalError(String lexeme, String description, int line, int column) {
            this.lexeme = lexeme;
            this.description = description;
            this.line = line;
            this.column = column;
        }

        public String getLexeme() { return lexeme; }
        public String getDescription() { return description; }
        public int getLine() { return line; }
        public int getColumn() { return column; }

        // Printable lexeme for the tables (tabs and newlines made visible).
        public String getDisplayLexeme() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lexeme.length(); i++) {
                char ch = lexeme.charAt(i);
                if (ch == '\n') {
                    sb.append("\\n");
                } else if (ch == '\r') {
                    sb.append("\\r");
                } else if (ch == '\t') {
                    sb.append("\\t");
                } else {
                    sb.append(ch);
                }
            }
            return sb.toString();
        }
    }

    // ===== Instance fields =====

    private final String source;
    private int pos;
    private int line;
    private int column;

    // Position just after the last character. Pass 2 gives EOF this position.
    private int eofLine = 1;
    private int eofColumn = 1;

    private final List<Token> intermediateTokens = new ArrayList<>();
    private List<Token> finalTokens = new ArrayList<>();
    private final List<LexicalError> errors = new ArrayList<>();

    // Error descriptions created in Pass 1, keyed by the ERROR token itself.
    private final Map<Token, String> errorMessages = new IdentityHashMap<>();

    // Creates a lexer for the given source code. The source can be any length.
    // A leading byte-order mark (\uFEFF), which some editors add, is removed.
    public Lexer(String source) {
        if (source == null) {
            throw new IllegalArgumentException("Source code must not be null.");
        }
        if (source.startsWith("\uFEFF")) {
            source = source.substring(1);
        }
        this.source = source;
    }

    // ===== Public API =====

    // Runs both passes and returns the final token list (ends with exactly one EOF).
    public List<Token> tokenize() {
        List<Token> intermediate = runPass1();
        return runPass2(intermediate);
    }

    // The intermediate tokens from Pass 1 (no EOF).
    public List<Token> getIntermediateTokens() {
        return Collections.unmodifiableList(intermediateTokens);
    }

    // The finalized tokens from Pass 2.
    public List<Token> getTokens() {
        return Collections.unmodifiableList(finalTokens);
    }

    // The lexical errors, in source order.
    public List<LexicalError> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    // =====================================================================
    // PASS 1 - Scanning and recognition
    // =====================================================================

    // Scans the whole source and returns the intermediate token list.
    public List<Token> runPass1() {
        pos = 0;
        line = 1;
        column = 1;
        intermediateTokens.clear();
        finalTokens = new ArrayList<>();
        errors.clear();
        errorMessages.clear();

        while (pos < source.length()) {
            if (isWhitespace(peek(0))) {
                skipWhitespace();       // read but do not tokenize
            } else {
                scanToken();
            }
        }

        eofLine = line;
        eofColumn = column;
        return getIntermediateTokens();
    }

    // Recognizes exactly one lexeme, starting at the current position,
    // by moving through the states of the DFA until a final state is reached.
    // The caller guarantees that the current character is not whitespace.
    private void scanToken() {
        final int startPos = pos;
        final int startLine = line;
        final int startColumn = column;

        State state = State.START;
        TokenType result = null;   // token type when the lexeme is valid
        String errorMsg = null;    // description when the lexeme is malformed
        boolean skip = false;      // true for comments: recognized, but no token is made

        while (!state.isFinal()) {
            int c = peek(0);       // current character, or -1 at end of source

            switch (state) {

                // ---------- Beginning of a lexeme ----------
                case START:
                    if (isWordStart(c)) {
                        advance();
                        state = State.IN_WORD;
                    } else if (isDigit(c)) {
                        advance();
                        state = State.IN_INTEGER;
                    } else if (c == '"') {
                        advance();
                        state = State.IN_STRING;
                    } else if (c == '\'') {
                        advance();
                        state = State.CHAR_OPEN;
                    } else if (c == '#') {
                        advance();
                        state = State.HASH;
                    } else if (atIncDec()) {
                        result = readIncDec();
                        if (result == null) {
                            errorMsg = INC_DEC_ERROR;
                            state = State.ERROR_STATE;
                        } else {
                            state = State.DONE;
                        }
                    } else if (operatorStartState(c) != null) {
                        State next = operatorStartState(c);
                        advance();
                        state = next;
                    } else if (delimiterType(c) != null) {
                        result = delimiterType(c);
                        advance();
                        state = State.DONE;
                    } else {
                        // Not part of any GamiPhi token
                        int codePoint = source.codePointAt(pos);
                        advance();
                        if (Character.charCount(codePoint) == 2) {
                            advance();          // second half of a surrogate pair
                            column--;           // but it is still one column
                        }
                        errorMsg = "Invalid character " + describeChar(codePoint);
                        state = State.ERROR_STATE;
                    }
                    break;

                // ---------- Words ----------
                case IN_WORD:
                    if (isWordPart(c)) {
                        advance();
                    } else {
                        // The complete word has been read, so classify it now.
                        result = classifyWord(source.substring(startPos, pos));
                        state = State.DONE;
                        if (result == TokenType.ID && atIncDec()) {
                            result = readIncDec();
                            if (result == null) {
                                errorMsg = INC_DEC_ERROR;
                                state = State.ERROR_STATE;
                            }
                        }
                    }
                    break;

                // ---------- Numbers ----------
                case IN_INTEGER:
                    if (isDigit(c)) {
                        advance();
                    } else if (c == '.' && isDigit(peek(1))) {
                        advance();              // lookahead: digit follows, so this is a decimal point
                        state = State.DECIMAL_POINT;
                    } else if (isWordPart(c)) {
                        consumeWordRest();
                        errorMsg = "Malformed number: unexpected characters after the digits";
                        state = State.ERROR_STATE;
                    } else if (atIncDec()) {
                        result = readIncDec();
                        if (result == null) {
                            errorMsg = INC_DEC_ERROR;
                            state = State.ERROR_STATE;
                        } else {
                            state = State.DONE;
                        }
                    } else {
                        result = TokenType.INT_LIT;
                        state = State.DONE;
                    }
                    break;

                case DECIMAL_POINT:
                    if (isDigit(c)) {
                        advance();
                        state = State.IN_DECIMAL;
                    } else {
                        errorMsg = "Malformed decimal literal: digit expected after '.'";
                        state = State.ERROR_STATE;
                    }
                    break;

                case IN_DECIMAL:
                    if (isDigit(c)) {
                        advance();
                    } else if (c == 'f') {
                        advance();              // optional 'f' suffix, as in 2.0f
                        if (isWordPart(peek(0))) {
                            consumeWordRest();
                            errorMsg = "Malformed decimal literal: unexpected characters after 'f'";
                            state = State.ERROR_STATE;
                        } else {
                            result = TokenType.DEC_LIT;
                            state = State.DONE;
                            if (atIncDec()) {
                                result = readIncDec();
                                if (result == null) {
                                    errorMsg = INC_DEC_ERROR;
                                    state = State.ERROR_STATE;
                                }
                            }
                        }
                    } else if (isWordPart(c)) {
                        consumeWordRest();
                        errorMsg = "Malformed decimal literal: unexpected characters after the digits";
                        state = State.ERROR_STATE;
                    } else if (atIncDec()) {
                        result = readIncDec();
                        if (result == null) {
                            errorMsg = INC_DEC_ERROR;
                            state = State.ERROR_STATE;
                        } else {
                            state = State.DONE;
                        }
                    } else {
                        result = TokenType.DEC_LIT;
                        state = State.DONE;
                    }
                    break;

                // ---------- String literals ----------
                case IN_STRING:
                    if (c == -1 || isNewline(c)) {
                        errorMsg = "Unterminated string literal: closing '\"' is missing";
                        state = State.ERROR_STATE;
                    } else if (c == '"') {
                        advance();
                        if (errorMsg != null) {
                            state = State.ERROR_STATE;   // an invalid escape was found earlier
                        } else {
                            result = TokenType.STR_LIT;
                            state = State.DONE;
                        }
                    } else if (c == '\\') {
                        advance();
                        state = State.STRING_ESCAPE;
                    } else {
                        advance();
                    }
                    break;

                case STRING_ESCAPE:
                    if (c == -1 || isNewline(c)) {
                        errorMsg = "Unterminated string literal: closing '\"' is missing";
                        state = State.ERROR_STATE;
                    } else {
                        if (!VALID_ESCAPES.contains((char) c) && errorMsg == null) {
                            errorMsg = "Invalid escape sequence '\\" + (char) c + "' in string literal";
                        }
                        advance();
                        state = State.IN_STRING;
                    }
                    break;

                // ---------- Character literals ----------
                case CHAR_OPEN:
                    if (c == -1 || isNewline(c)) {
                        errorMsg = "Unterminated character literal: closing ''' is missing";
                        state = State.ERROR_STATE;
                    } else if (c == '\'') {
                        advance();
                        errorMsg = "Empty character literal";
                        state = State.ERROR_STATE;
                    } else if (c == '\\') {
                        advance();
                        state = State.CHAR_ESCAPE;
                    } else {
                        advance();
                        state = State.CHAR_BODY;
                    }
                    break;

                case CHAR_ESCAPE:
                    if (c == -1 || isNewline(c)) {
                        errorMsg = "Unterminated character literal: closing ''' is missing";
                        state = State.ERROR_STATE;
                    } else {
                        if (!VALID_ESCAPES.contains((char) c)) {
                            errorMsg = "Invalid escape sequence '\\" + (char) c + "' in character literal";
                        }
                        advance();
                        state = State.CHAR_BODY;
                    }
                    break;

                case CHAR_BODY:
                    if (c == -1 || isNewline(c)) {
                        errorMsg = "Unterminated character literal: closing ''' is missing";
                        state = State.ERROR_STATE;
                    } else if (c == '\'') {
                        advance();
                        if (errorMsg != null) {
                            state = State.ERROR_STATE;
                        } else {
                            result = TokenType.CHAR_LIT;
                            state = State.DONE;
                        }
                    } else {
                        // More than one character before the closing quote.
                        if (errorMsg == null) {
                            errorMsg = "Malformed character literal: it must contain exactly one character";
                        }
                        advance();
                    }
                    break;

                // ---------- Comments ----------
                case HASH:
                    if (c == '#') {
                        advance();                       // "##" starts a multi-line comment
                        state = State.IN_MULTI_LINE_COMMENT;
                    } else {
                        state = State.IN_SINGLE_LINE_COMMENT;   // do not consume c
                    }
                    break;

                case IN_SINGLE_LINE_COMMENT:
                    if (c == -1 || isNewline(c)) {
                        skip = true;                    // comment is skipped, not tokenized
                        state = State.DONE;
                    } else {
                        advance();
                    }
                    break;

                case IN_MULTI_LINE_COMMENT:
                    if (c == -1) {
                        errorMsg = "Unterminated multi-line comment: closing '##' is missing";
                        state = State.ERROR_STATE;
                    } else if (c == '#') {
                        advance();
                        state = State.MULTI_LINE_COMMENT_HASH;
                    } else {
                        advance();                       // advance() keeps line numbers correct
                    }
                    break;

                case MULTI_LINE_COMMENT_HASH:
                    if (c == -1) {
                        errorMsg = "Unterminated multi-line comment: closing '##' is missing";
                        state = State.ERROR_STATE;
                    } else if (c == '#') {
                        advance();
                        skip = true;                    // comment is skipped, not tokenized
                        state = State.DONE;
                    } else {
                        state = State.IN_MULTI_LINE_COMMENT;    // a single '#' does not close it
                    }
                    break;

                // ---------- Operators (longest match) ----------
                case PLUS:
                    if (c == '=') {
                        advance();
                        result = TokenType.ADD_ASSIGN_OP;
                    } else {
                        result = TokenType.ADD_OP;
                    }
                    state = State.DONE;
                    break;

                case MINUS:
                    if (c == '=') {
                        advance();
                        result = TokenType.SUB_ASSIGN_OP;
                    } else {
                        result = TokenType.SUB_OP;
                    }
                    state = State.DONE;
                    break;

                case STAR:
                    if (c == '*') {
                        advance();
                        result = TokenType.EXP_OP;
                    } else if (c == '=') {
                        advance();
                        result = TokenType.MUL_ASSIGN_OP;
                    } else {
                        result = TokenType.MUL_OP;
                    }
                    state = State.DONE;
                    break;

                case SLASH:
                    if (c == '=') {
                        advance();
                        result = TokenType.DIV_ASSIGN_OP;
                    } else {
                        result = TokenType.DIV_OP;
                    }
                    state = State.DONE;
                    break;

                case PERCENT:
                    if (c == '=') {
                        advance();
                        result = TokenType.MOD_ASSIGN_OP;
                    } else {
                        result = TokenType.MOD_OP;
                    }
                    state = State.DONE;
                    break;

                case EQUAL:
                    if (c == '=') {
                        advance();
                        result = TokenType.EQ_OP;
                    } else {
                        result = TokenType.ASSIGN_OP;
                    }
                    state = State.DONE;
                    break;

                case BANG:
                    if (c == '=') {
                        advance();
                        result = TokenType.NEQ_OP;
                    } else {
                        result = TokenType.NOT_OP;
                    }
                    state = State.DONE;
                    break;

                case LESS:
                    if (c == '=') {
                        advance();
                        result = TokenType.LTE_OP;
                    } else {
                        result = TokenType.LT_OP;
                    }
                    state = State.DONE;
                    break;

                case GREATER:
                    if (c == '=') {
                        advance();
                        result = TokenType.GTE_OP;
                    } else {
                        result = TokenType.GT_OP;
                    }
                    state = State.DONE;
                    break;

                case AMPERSAND:
                    if (c == '&') {
                        advance();
                        result = TokenType.AND_OP;
                        state = State.DONE;
                    } else {
                        errorMsg = "Invalid character '&': GamiPhi only has the '&&' operator";
                        state = State.ERROR_STATE;
                    }
                    break;

                case PIPE:
                    if (c == '|') {
                        advance();
                        result = TokenType.OR_OP;
                        state = State.DONE;
                    } else {
                        errorMsg = "Invalid character '|': GamiPhi only has the '||' operator";
                        state = State.ERROR_STATE;
                    }
                    break;

                case TILDE:
                    if (c == '=') {
                        advance();
                        result = TokenType.LIVE_ASSIGN_OP;
                        state = State.DONE;
                    } else {
                        errorMsg = "Invalid character '~': GamiPhi only has the '~=' operator";
                        state = State.ERROR_STATE;
                    }
                    break;

                default:
                    errorMsg = "Internal lexer error: unexpected state " + state;
                    state = State.ERROR_STATE;
                    break;
            }
        }

        // Safety net: every lexeme must consume at least one character.
        if (pos == startPos) {
            advance();
        }

        String lexeme = source.substring(startPos, pos);

        if (state == State.ERROR_STATE) {
            Token errorToken = new Token(lexeme, TokenType.ERROR, startLine, startColumn);
            intermediateTokens.add(errorToken);
            errorMessages.put(errorToken, errorMsg);
        } else if (!skip) {
            intermediateTokens.add(new Token(lexeme, result, startLine, startColumn));
        }
    }

    // =====================================================================
    // PASS 2 - Validation and finalization
    // =====================================================================

    // Validates the intermediate tokens and returns the final token list.
    // This method never reads the original source text.
    public List<Token> runPass2(List<Token> intermediate) {
        errors.clear();
        List<Token> result = new ArrayList<>();

        for (Token token : intermediate) {
            if (token.getType() == TokenType.EOF) {
                continue;                       // EOF is added only once, below
            }
            result.add(finalizeToken(token));
        }

        result.add(new Token("", TokenType.EOF, eofLine, eofColumn));
        finalTokens = result;
        return getTokens();
    }

    // Validates one token. Returns the same token, a corrected copy, or an ERROR token.
    private Token finalizeToken(Token token) {
        TokenType type = token.getType();
        String lexeme = token.getLexeme();

        // ERROR tokens from Pass 1: keep them and record their description.
        if (type == TokenType.ERROR) {
            String description = errorMessages.get(token);
            if (description == null) {
                description = "Invalid or unrecognized lexeme";
            }
            errors.add(new LexicalError(lexeme, description, token.getLine(), token.getColumn()));
            return token;
        }

        // Words: keywords, reserved words, identifiers
        if (isWordType(type)) {
            if (!isValidWord(lexeme)) {
                return rejectToken(token, "Malformed word: invalid identifier characters");
            }
            TokenType expected = classifyWord(lexeme);          // keywords first, then identifier
            if (expected == TokenType.ID && lexeme.length() > MAX_IDENTIFIER_LENGTH) {
                return rejectToken(token, "Identifier exceeds the maximum length of "
                        + MAX_IDENTIFIER_LENGTH + " characters (found " + lexeme.length() + ")");
            }
            return (expected == type) ? token : token.withType(expected);
        }

        // ++ and --: the lexeme is an optional operand followed by the operator
        if (type == TokenType.UNARY_INC || type == TokenType.UNARY_DEC) {
            return validateIncDec(token);
        }

        // Operators and delimiters: the lexeme must match the official table
        if (SYMBOLS.containsValue(type)) {
            TokenType expected = SYMBOLS.get(lexeme);
            if (expected == null) {
                return rejectToken(token, "Unknown operator or delimiter '" + lexeme + "'");
            }
            return (expected == type) ? token : token.withType(expected);
        }

        switch (type) {
            case INT_LIT:
                return isValidInteger(lexeme) ? token : rejectToken(token, "Invalid integer literal");
            case DEC_LIT:
                return lexeme.matches("[0-9]+\\.[0-9]+f?")
                        ? token : rejectToken(token, "Invalid decimal literal");
            case STR_LIT:
                return (lexeme.length() >= 2 && lexeme.startsWith("\"") && lexeme.endsWith("\""))
                        ? token : rejectToken(token, "Invalid string literal");
            case CHAR_LIT:
                return (lexeme.length() >= 3 && lexeme.startsWith("'") && lexeme.endsWith("'"))
                        ? token : rejectToken(token, "Invalid character literal");
            default:
                return token;
        }
    }

    // Checks "++" / "--", alone or directly after an identifier or a number (3++, x--).
    private Token validateIncDec(Token token) {
        String lexeme = token.getLexeme();
        String op = (token.getType() == TokenType.UNARY_INC) ? "++" : "--";
        if (!lexeme.endsWith(op)) {
            return rejectToken(token, "Invalid increment/decrement operator");
        }
        String operand = lexeme.substring(0, lexeme.length() - 2);
        if (operand.isEmpty() || isValidInteger(operand) || operand.matches("[0-9]+\\.[0-9]+f?")) {
            return token;
        }
        if (isValidWord(operand) && classifyWord(operand) == TokenType.ID) {
            if (operand.length() > MAX_IDENTIFIER_LENGTH) {
                return rejectToken(token, "Identifier exceeds the maximum length of "
                        + MAX_IDENTIFIER_LENGTH + " characters (found " + operand.length() + ")");
            }
            return token;
        }
        return rejectToken(token, "Invalid operand before '" + op + "'");
    }

    // Converts a token that failed validation into an ERROR token and records the error.
    private Token rejectToken(Token token, String description) {
        Token errorToken = new Token(token.getLexeme(), TokenType.ERROR,
                token.getLine(), token.getColumn());
        errors.add(new LexicalError(token.getLexeme(), description,
                token.getLine(), token.getColumn()));
        return errorToken;
    }

    // =====================================================================
    // Helper methods
    // =====================================================================

    // Decides whether a complete word is a keyword, reserved word, or identifier.
    private static TokenType classifyWord(String word) {
        TokenType type = KEYWORDS.get(word);
        if (type != null) {
            return type;
        }
        type = RESERVED_WORDS.get(word);
        if (type != null) {
            return type;
        }
        return TokenType.ID;
    }

    // True for ID and for every keyword or reserved word type.
    private static boolean isWordType(TokenType type) {
        return type == TokenType.ID
                || KEYWORDS.containsValue(type)
                || RESERVED_WORDS.containsValue(type);
    }

    // A valid word starts with a letter or '_' and contains only letters, digits, '_'.
    private static boolean isValidWord(String word) {
        if (word.isEmpty() || !isWordStart(word.charAt(0))) {
            return false;
        }
        for (int i = 1; i < word.length(); i++) {
            if (!isWordPart(word.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isValidInteger(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if (!isDigit(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    // Maps the first character of a multi-character operator to its starting state.
    private static State operatorStartState(int c) {
        switch (c) {
            case '+': return State.PLUS;
            case '-': return State.MINUS;
            case '*': return State.STAR;
            case '/': return State.SLASH;
            case '%': return State.PERCENT;
            case '=': return State.EQUAL;
            case '!': return State.BANG;
            case '<': return State.LESS;
            case '>': return State.GREATER;
            case '&': return State.AMPERSAND;
            case '|': return State.PIPE;
            case '~': return State.TILDE;
            default:  return null;
        }
    }

    // Maps a single-character delimiter to its token type, or null if c is not one.
    private static TokenType delimiterType(int c) {
        switch (c) {
            case ';': return TokenType.EOS_DEL;
            case ',': return TokenType.COMMA_DEL;
            case '.': return TokenType.ACCESS_DEL;
            case '(': return TokenType.OPEN_PAREN_DEL;
            case ')': return TokenType.CLOSE_PAREN_DEL;
            case '[': return TokenType.OPEN_LIST_DEL;
            case ']': return TokenType.CLOSE_LIST_DEL;
            case '{': return TokenType.OPEN_BLOCK_DEL;
            case '}': return TokenType.CLOSE_BLOCK_DEL;
            default:  return null;
        }
    }

    // Describes a bad character for an error message (printable or U+XXXX code).
    private static String describeChar(int codePoint) {
        if (codePoint > 32 && codePoint < 127) {
            return "'" + (char) codePoint + "'";
        }
        return String.format("U+%04X", codePoint);
    }

    // ===== Character classification (ASCII only - an assumption) =====

    private static boolean isLetter(int c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private static boolean isDigit(int c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isWordStart(int c) {
        return isLetter(c) || c == '_';
    }

    private static boolean isWordPart(int c) {
        return isLetter(c) || isDigit(c) || c == '_';
    }

    // Space, tab, or a line break. These are skipped, never tokenized.
    private static boolean isWhitespace(int c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r';
    }

    private static boolean isNewline(int c) {
        return c == '\n' || c == '\r';
    }

    // ===== Reading the source =====

    // Looks at the character 'offset' positions ahead without consuming it. Returns -1 past the end.
    private int peek(int offset) {
        int index = pos + offset;
        return (index < source.length()) ? source.charAt(index) : -1;
    }

    // Consumes one character and updates the line and column counters.
    // A line break is "\n", "\r\n" (counted once, on the "\n"), or a lone "\r".
    private void advance() {
        char ch = source.charAt(pos++);
        boolean loneCarriageReturn = ch == '\r'
                && (pos >= source.length() || source.charAt(pos) != '\n');
        if (ch == '\n' || loneCarriageReturn) {
            line++;
            column = 1;
        } else {
            column++;
        }
    }

    // Consumes spaces, tabs and line breaks without producing any token.
    private void skipWhitespace() {
        while (isWhitespace(peek(0))) {
            advance();
        }
    }

    // True when the next two characters are "++" or "--".
    private boolean atIncDec() {
        int c = peek(0);
        return (c == '+' || c == '-') && peek(1) == c;
    }

    // Consumes a run of + or -. Exactly two gives UNARY_INC / UNARY_DEC; three or more gives null (error).
    private TokenType readIncDec() {
        int op = peek(0);
        int count = 0;
        while (peek(0) == op) {
            advance();
            count++;
        }
        if (count != 2) {
            return null;
        }
        return (op == '+') ? TokenType.UNARY_INC : TokenType.UNARY_DEC;
    }

    // Consumes the rest of a run of letters, digits and underscores.
    private void consumeWordRest() {
        while (isWordPart(peek(0))) {
            advance();
        }
    }
}