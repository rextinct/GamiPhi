package parser;

import static lexer.TokenType.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import lexer.Token;
import lexer.TokenType;
import parser.SyntaxError.Category;

// Recursive descent parser for GamiPhi. Checks syntax only (no semantic analysis).
// Parsing stops at the first syntax error.
public final class Parser {

    // Thrown to stop parsing at the first error. The error is already recorded.
    private static final class ParseException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        ParseException() {
            super(null, null, false, false);
        }
    }

    // One grammar rule that returns a node.
    private interface Rule {
        ParseNode parse();
    }

    private final List<Token> tokens = new ArrayList<>();
    private final List<SyntaxError> errors = new ArrayList<>();
    private int pos = 0;
    private boolean scannerImported = false;

    // ERROR tokens are dropped here (the lexer reports them separately).
    // An EOF token is added if the list does not end with one.
    public Parser(List<Token> input) {
        if (input == null) {
            throw new IllegalArgumentException("Token list must not be null.");
        }
        for (Token t : input) {
            if (!t.isError()) {
                tokens.add(t);
            }
        }
        if (tokens.isEmpty() || tokens.get(tokens.size() - 1).getType() != EOF) {
            int line = 1;
            int column = 1;
            if (!tokens.isEmpty()) {
                Token last = tokens.get(tokens.size() - 1);
                line = last.getLine();
                column = last.getColumn() + last.getLexeme().length();
            }
            tokens.add(new Token("", EOF, line, column));
        }
    }

    // ===== Public API =====

    // Program = [ ImportDecl ] { TopItem } EOF
    // Parsing stops at the first syntax error, which is stored in getErrors().
    public ParseNode parse() {
        pos = 0;
        errors.clear();
        scannerImported = false;

        ParseNode program = new ParseNode("Program");
        try {
            if (check(IMPORT_RW)) {
                program.add(parseImportDecl());
            }
            while (!isAtEnd()) {
                program.add(parseTopItem());
            }
        } catch (ParseException e) {
            // The first syntax error is already recorded. Stop parsing.
        }
        return program;
    }

    // Holds at most one error.
    public List<SyntaxError> getErrors() {
        return Collections.unmodifiableList(errors);
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    // =====================================================================
    // Top level
    // =====================================================================

    private ParseNode parseTopItem() {
        switch (current().getType()) {
            case KEEP_RW: {
                Token kw = advance();
                return new ParseNode("KeepDecl", kw).add(parseDeclaration());
            }
            case ENTITY_RW:     return parseEntityDecl();
            case COMP_RW:       return parseCompDecl();
            case BEHAVIOR_RW:   return parseBehaviorDecl();
            case SCENE_RW:      return parseSceneDecl();
            case TRIGGER_ON_RW: return parseTriggerDecl();
            case TOUCH_RW:      return parseTouchDecl();
            case PUBLIC_RW:
            case PRIVATE_RW:
            case PROTECTED_RW:
            case STATIC_RW:
            case ABSTRACT_RW:
            case CLASS_RW:
            case ENUM_RW:
            case VOID_RW:
                return parseModifiedDecl();
            default:
                return parseStatement();
        }
    }

    // ImportDecl = IMPORT_RW 'java' '.' 'util' '.' 'Scanner' ';'
    private ParseNode parseImportDecl() {
        Token kw = advance();
        String only = "Missing '.' in the import. Only java.util.Scanner can be imported.";
        consumeWord("java");
        consume(ACCESS_DEL, only);
        consumeWord("util");
        consume(ACCESS_DEL, only);
        Token name = consumeWord("Scanner");
        consume(EOS_DEL, "Missing semicolon after import.");
        scannerImported = true;
        return new ParseNode("ImportDecl", kw).add(leaf("Name", name));
    }

    // Consumes an ID token whose lexeme is exactly 'word'.
    private Token consumeWord(String word) {
        Token t = current();
        if (t.getType() == ID && t.getLexeme().equals(word)) {
            return advance();
        }
        throw error(t, "'" + word + "'",
                "Only java.util.Scanner can be imported (expected '" + word + "' here).",
                Category.INVALID_CONSTRUCT);
    }

    // The only library name GamiPhi knows. Using it without the import is an error.
    private void checkScanner(Token t) {
        if (t.getType() == ID && t.getLexeme().equals("Scanner") && !scannerImported) {
            throw error(t, "import java.util.Scanner;",
                    "'Scanner' is used but java.util.Scanner is not imported. "
                    + "Add 'import java.util.Scanner;' at the top of the file.",
                    Category.INVALID_CONSTRUCT);
        }
    }

    private ParseNode parseEntityDecl() {
        Token kw = advance();
        Token name = consume(ID, "Expected entity name after ENTITY.");
        return new ParseNode("EntityDecl", kw).add(leaf("Name", name)).add(parseBlock());
    }

    private ParseNode parseCompDecl() {
        Token kw = advance();
        Token name = consume(ID, "Expected component name after COMP.");
        ParseNode node = new ParseNode("CompDecl", kw).add(leaf("Name", name));
        consume(OPEN_BLOCK_DEL, "Missing '{' to open the COMP body.");
        parseItems(node, this::parseDeclaration);
        consume(CLOSE_BLOCK_DEL, "Missing '}' to close the COMP body.");
        return node;
    }

    private ParseNode parseBehaviorDecl() {
        Token kw = advance();
        Token name = consume(ID, "Expected behavior name after BEHAVIOR.");
        ParseNode node = new ParseNode("BehaviorDecl", kw).add(leaf("Name", name));
        if (check(OPEN_PAREN_DEL)) {
            node.add(parseParamList());
        }
        consume(OPEN_BLOCK_DEL, "Missing '{' to open the BEHAVIOR body.");
        parseItems(node, this::parseBehaviorItem);
        consume(CLOSE_BLOCK_DEL, "Missing '}' to close the BEHAVIOR body.");
        return node;
    }

    private ParseNode parseBehaviorItem() {
        if (isModifier(current().getType()) || check(VOID_RW)) {
            return parseFunctionDecl();
        }
        return parseStatement();
    }

    private ParseNode parseSceneDecl() {
        Token kw = advance();
        Token name = consume(ID, "Expected scene name after SCENE.");
        return new ParseNode("SceneDecl", kw).add(leaf("Name", name)).add(parseBlock());
    }

    // TRIGGER_ON name [params] { cond; {cond;} } TRIGGER block
    private ParseNode parseTriggerDecl() {
        Token kw = advance();
        Token name = consume(ID, "Expected trigger name after TRIGGER_ON.");
        ParseNode node = new ParseNode("TriggerDecl", kw).add(leaf("Name", name));
        if (check(OPEN_PAREN_DEL)) {
            node.add(parseParamList());
        }
        consume(OPEN_BLOCK_DEL, "Missing '{' to open the TRIGGER_ON conditions.");
        ParseNode conditions = new ParseNode("Conditions");
        conditions.add(parseConditionItem());                 // at least one condition
        parseItems(conditions, this::parseConditionItem);
        consume(CLOSE_BLOCK_DEL, "Missing '}' to close the TRIGGER_ON conditions.");
        node.add(conditions);
        consume(TRIGGER_RW, "Expected TRIGGER block after the TRIGGER_ON conditions.");
        node.add(parseBlock());
        return node;
    }

    private ParseNode parseConditionItem() {
        ParseNode expr = parseExpr();
        consume(EOS_DEL, "Missing semicolon after trigger condition.");
        return expr;
    }

    private ParseNode parseTouchDecl() {
        Token kw = advance();
        return new ParseNode("TouchDecl", kw).add(parseParamList()).add(parseBlock());
    }

    // {Modifier} (ClassRest | EnumRest | FunctionRest)
    private ParseNode parseModifiedDecl() {
        ParseNode modifiers = new ParseNode("Modifiers");
        parseModifiers(modifiers);
        ParseNode rest;
        if (check(CLASS_RW)) {
            rest = parseClassRest();
        } else if (check(ENUM_RW)) {
            rest = parseEnumRest();
        } else if (check(VOID_RW)) {
            rest = parseFunctionRest();
        } else {
            throw error(current(), "CLASS_RW, ENUM_RW or VOID_RW",
                    "Expected class, enum or void after the modifiers.", Category.UNEXPECTED_TOKEN);
        }
        return new ParseNode("ModifiedDecl").add(modifiers).add(rest);
    }

    private ParseNode parseClassRest() {
        Token kw = advance();
        Token name = consume(ID, "Expected class name after class.");
        ParseNode node = new ParseNode("ClassDecl", kw).add(leaf("Name", name));
        if (match(EXTENDS_RW)) {
            Token ext = previous();
            checkScanner(current());
            Token parent = consume(ID, "Expected superclass name after extends.");
            node.add(new ParseNode("Extends", ext).add(leaf("Name", parent)));
        }
        consume(OPEN_BLOCK_DEL, "Missing '{' to open the class body.");
        parseItems(node, this::parseClassMember);
        consume(CLOSE_BLOCK_DEL, "Missing '}' to close the class body.");
        return node;
    }

    private ParseNode parseClassMember() {
        ParseNode member = new ParseNode("ClassMember");
        parseModifiers(member);
        if (check(VOID_RW)) {
            member.add(parseFunctionRest());
        } else {
            member.add(parseDeclaration());
        }
        return member;
    }

    private ParseNode parseEnumRest() {
        Token kw = advance();
        Token name = consume(ID, "Expected enum name after enum.");
        ParseNode node = new ParseNode("EnumDecl", kw).add(leaf("Name", name));
        consume(OPEN_BLOCK_DEL, "Missing '{' to open the enum body.");
        if (!check(CLOSE_BLOCK_DEL)) {
            node.add(leaf("Constant", consume(ID, "Expected enum constant name.")));
            while (match(COMMA_DEL)) {
                node.add(leaf("Constant", consume(ID, "Expected enum constant name after ','.")));
            }
            if (!check(CLOSE_BLOCK_DEL)) {
                throw error(current(), "COMMA_DEL or CLOSE_BLOCK_DEL",
                        "Expected ',' or '}' in the enum body.", Category.UNEXPECTED_TOKEN);
            }
        }
        consume(CLOSE_BLOCK_DEL, "Missing '}' to close the enum body.");
        return node;
    }

    private ParseNode parseFunctionDecl() {
        ParseNode node = new ParseNode("FunctionDecl");
        parseModifiers(node);
        node.add(parseFunctionRest());
        return node;
    }

    // void ID ParamList (Block | ';')
    private ParseNode parseFunctionRest() {
        Token kw = consume(VOID_RW, "Expected 'void' in the function declaration.");
        Token name = consume(ID, "Expected function name after void.");
        ParseNode node = new ParseNode("Function", kw).add(leaf("Name", name)).add(parseParamList());
        if (check(OPEN_BLOCK_DEL)) {
            node.add(parseBlock());
        } else if (check(EOS_DEL)) {
            advance();
        } else {
            throw error(current(), "OPEN_BLOCK_DEL or EOS_DEL",
                    "Expected '{' or ';' after the function parameter list.", Category.UNEXPECTED_TOKEN);
        }
        return node;
    }

    private void parseModifiers(ParseNode parent) {
        while (isModifier(current().getType())) {
            parent.add(leaf("Modifier", advance()));
        }
    }

    private ParseNode parseParamList() {
        consume(OPEN_PAREN_DEL, "Missing '(' before the parameter list.");
        ParseNode list = new ParseNode("ParamList");
        if (!check(CLOSE_PAREN_DEL)) {
            list.add(parseParam());
            while (match(COMMA_DEL)) {
                list.add(parseParam());
            }
            if (!check(CLOSE_PAREN_DEL)) {
                throw error(current(), "COMMA_DEL or CLOSE_PAREN_DEL",
                        "Expected ',' or ')' in the parameter list.", Category.UNEXPECTED_TOKEN);
            }
        }
        consume(CLOSE_PAREN_DEL, "Missing ')' to close the parameter list.");
        return list;
    }

    // Param = (Type | ENTITY) ID
    private ParseNode parseParam() {
        ParseNode type = check(ENTITY_RW) ? leaf("Type", advance()) : parseType();
        Token name = consume(ID, "Expected parameter name.");
        return new ParseNode("Param").add(type).add(leaf("Name", name));
    }

    // =====================================================================
    // Statements
    // =====================================================================

    private ParseNode parseBlock() {
        consume(OPEN_BLOCK_DEL, "Missing '{' to open a block.");
        ParseNode block = new ParseNode("Block");
        parseItems(block, this::parseStatement);
        consume(CLOSE_BLOCK_DEL, "Missing '}' to close the block.");
        return block;
    }

    private ParseNode parseStatement() {
        Token t = current();
        switch (t.getType()) {
            case PRINT_KW:     return parsePrintStmt();
            case IF_KW:        return parseIfStmt();
            case WHEN_RW:      return parseWhenStmt();
            case WHILE_KW:     return parseWhileStmt();
            case DO_KW:        return parseDoWhileStmt();
            case FOR_KW:       return parseForStmt();
            case AFTER_RW:     return parseAfterStmt();
            case WAIT_RW:      return parseWaitStmt();
            case LOAD_RW:      return parseLoadStmt();
            case BACK_RW:      return parseBackStmt();
            case SPOTLIGHT_RW: return parseSpotlightStmt();
            case ADD_RW:       return parseAddStmt();
            case USE_RW:       return parseUseStmt();
            case RETURN_KW:    return parseReturnStmt();
            case IMPORT_RW:
                throw error(t, "a statement",
                        "'import' is only allowed once, at the very top of the file, before any other code.",
                        Category.UNEXPECTED_TOKEN);
            case BREAK_KW:
            case CONTINUE_KW: {
                advance();
                consume(EOS_DEL, "Missing semicolon after " + t.getLexeme() + ".");
                return new ParseNode(t.getType() == BREAK_KW ? "BreakStmt" : "ContinueStmt", t);
            }
            default:
                if (isDeclarationStart()) {
                    return parseDeclaration();
                }
                return parseExprStmt();
        }
    }

    // ReturnStmt = RETURN_KW ';'   (functions are void, so Return has no value)
    private ParseNode parseReturnStmt() {
        Token kw = advance();
        consume(EOS_DEL, "Missing semicolon after Return. Return takes no value.");
        return new ParseNode("ReturnStmt", kw);
    }

    // Declaration = SimpleDecl ';'
    private ParseNode parseDeclaration() {
        ParseNode decl = parseSimpleDecl();
        consume(EOS_DEL, "Missing semicolon after declaration.");
        return decl;
    }

    // Type ID [ ('=' | '~=') Expr [Mark ID] [SPAN '(' Expr ',' Expr ')'] ]
    // The initializer is optional (Int x;). Mark and SPAN need an initializer.
    private ParseNode parseSimpleDecl() {
        ParseNode decl = new ParseNode("Declaration");
        decl.add(parseType());
        decl.add(leaf("Name", consume(ID, "Expected a variable name in the declaration.")));
        if (!check(ASSIGN_OP) && !check(LIVE_ASSIGN_OP)) {
            if (check(EOS_DEL)) {
                return decl;                              // declaration without a value
            }
            if (check(MARK_KW) || check(SPAN_RW)) {
                throw error(current(), "ASSIGN_OP or LIVE_ASSIGN_OP",
                        "Mark and SPAN need an initializer: write '= value' before them.",
                        Category.MISSING_TOKEN);
            }
            throw error(current(), "ASSIGN_OP, LIVE_ASSIGN_OP or EOS_DEL",
                    "Expected '=', '~=' or ';' after the variable name.", Category.MISSING_TOKEN);
        }
        decl.add(leaf("AssignOp", advance()));
        decl.add(parseExpr());
        if (match(MARK_KW)) {
            Token kw = previous();
            Token unit = consume(ID, "Expected a unit name after Mark.");
            decl.add(new ParseNode("Mark", kw).add(leaf("Name", unit)));
        }
        if (check(SPAN_RW)) {
            Token kw = advance();
            consume(OPEN_PAREN_DEL, "Missing '(' after SPAN.");
            ParseNode min = parseExpr();
            consume(COMMA_DEL, "Missing ',' between the SPAN minimum and maximum.");
            ParseNode max = parseExpr();
            consume(CLOSE_PAREN_DEL, "Missing ')' to close SPAN.");
            decl.add(new ParseNode("Span", kw).add(min).add(max));
        }
        return decl;
    }

    private ParseNode parseType() {
        Token t = current();
        checkScanner(t);
        if (isDataType(t.getType()) || t.getType() == ID) {
            advance();
            return leaf("Type", t);
        }
        throw error(t, "Type",
                "Expected a type (Int, Float, Double, Bool, Char, String or a class name).",
                Category.UNEXPECTED_TOKEN);
    }

    private ParseNode parseExprStmt() {
        ParseNode simple = parseSimpleStmt();
        consume(EOS_DEL, "Missing semicolon after statement.");
        return new ParseNode("ExprStmt").add(simple);
    }

    // SimpleStmt = UnaryExpr [AssignOp Expr]
    private ParseNode parseSimpleStmt() {
        ParseNode left = parseUnaryExpr();
        if (isAssignOp(current().getType())) {
            Token op = advance();
            return new ParseNode("Assignment", op).add(left).add(parseExpr());
        }
        return left;
    }

    private ParseNode parsePrintStmt() {
        Token kw = advance();
        ParseNode expr = parseParenExpr("Print");
        consume(EOS_DEL, "Missing semicolon after Print.");
        return new ParseNode("PrintStmt", kw).add(expr);
    }

    private ParseNode parseIfStmt() {
        Token kw = advance();
        ParseNode cond = parseParenExpr("If");
        ParseNode node = new ParseNode("IfStmt", kw).add(cond).add(parseBlock());
        if (match(ELSE_KW)) {
            Token elseKw = previous();
            node.add(new ParseNode("Else", elseKw).add(check(IF_KW) ? parseIfStmt() : parseBlock()));
        }
        return node;
    }

    private ParseNode parseWhenStmt() {
        Token kw = advance();
        ParseNode cond = parseParenExpr("WHEN");
        return new ParseNode("WhenStmt", kw).add(cond).add(parseBlock());
    }

    private ParseNode parseWhileStmt() {
        Token kw = advance();
        ParseNode cond = parseParenExpr("While");
        return new ParseNode("WhileStmt", kw).add(cond).add(parseBlock());
    }

    private ParseNode parseDoWhileStmt() {
        Token kw = advance();
        ParseNode body = parseBlock();
        consume(WHILE_KW, "Expected While after the Do block.");
        ParseNode cond = parseParenExpr("While");
        consume(EOS_DEL, "Missing semicolon after Do-While.");
        return new ParseNode("DoWhileStmt", kw).add(body).add(cond);
    }

    private ParseNode parseForStmt() {
        Token kw = advance();
        consume(OPEN_PAREN_DEL, "Missing '(' after For.");
        ParseNode init = isDeclarationStart() ? parseSimpleDecl() : parseSimpleStmt();
        consume(EOS_DEL, "Missing ';' after the For initializer.");
        ParseNode cond = parseExpr();
        consume(EOS_DEL, "Missing ';' after the For condition.");
        ParseNode update = parseSimpleStmt();
        consume(CLOSE_PAREN_DEL, "Missing ')' to close the For header.");
        return new ParseNode("ForStmt", kw).add(init).add(cond).add(update).add(parseBlock());
    }

    private ParseNode parseAfterStmt() {
        Token kw = advance();
        ParseNode node = new ParseNode("AfterStmt", kw).add(parseExpr());
        if (match(SECONDS_RW)) {
            node.add(leaf("Unit", previous()));
        }
        node.add(parseBlock());
        return node;
    }

    private ParseNode parseWaitStmt() {
        Token kw = advance();
        ParseNode expr = parseParenExpr("WAIT");
        consume(EOS_DEL, "Missing semicolon after WAIT.");
        return new ParseNode("WaitStmt", kw).add(expr);
    }

    // LOAD (ID | '(' ID ')') [OVER] ';'
    private ParseNode parseLoadStmt() {
        Token kw = advance();
        ParseNode node = new ParseNode("LoadStmt", kw);
        if (match(OPEN_PAREN_DEL)) {
            node.add(leaf("Name", consume(ID, "Expected a scene name in LOAD.")));
            consume(CLOSE_PAREN_DEL, "Missing ')' after the LOAD scene name.");
        } else {
            node.add(leaf("Name", consume(ID, "Expected a scene name after LOAD.")));
        }
        if (match(OVER_RW)) {
            node.add(leaf("Over", previous()));
        }
        consume(EOS_DEL, "Missing semicolon after LOAD.");
        return node;
    }

    private ParseNode parseBackStmt() {
        Token kw = advance();
        consume(EOS_DEL, "Missing semicolon after BACK.");
        return new ParseNode("BackStmt", kw);
    }

    private ParseNode parseSpotlightStmt() {
        Token kw = advance();
        Token name = consume(ID, "Expected a name after SPOTLIGHT.");
        ParseNode node = new ParseNode("SpotlightStmt", kw).add(leaf("Name", name)).add(parseCallArgs());
        consume(EOS_DEL, "Missing semicolon after SPOTLIGHT.");
        return node;
    }

    private ParseNode parseAddStmt() {
        Token kw = advance();
        Token name = consume(ID, "Expected a component name after ADD.");
        ParseNode node = new ParseNode("AddStmt", kw).add(leaf("Name", name));
        if (check(OPEN_PAREN_DEL)) {
            node.add(parseCallArgs());
        }
        consume(EOS_DEL, "Missing semicolon after ADD.");
        return node;
    }

    private ParseNode parseUseStmt() {
        Token kw = advance();
        Token name = consume(ID, "Expected a behavior name after USE.");
        consume(EOS_DEL, "Missing semicolon after USE.");
        return new ParseNode("UseStmt", kw).add(leaf("Name", name));
    }

    // '(' Expr ')'
    private ParseNode parseParenExpr(String after) {
        consume(OPEN_PAREN_DEL, "Missing '(' after " + after + ".");
        ParseNode expr = parseExpr();
        consume(CLOSE_PAREN_DEL, "Missing ')' to close the " + after + " expression.");
        return expr;
    }

    // =====================================================================
    // Expressions (lowest to highest precedence)
    // =====================================================================

    private ParseNode parseExpr() {
        ParseNode left = parseAndExpr();
        while (check(OR_OP)) {
            Token op = advance();
            left = binary(op, left, parseAndExpr());
        }
        return left;
    }

    private ParseNode parseAndExpr() {
        ParseNode left = parseEqExpr();
        while (check(AND_OP)) {
            Token op = advance();
            left = binary(op, left, parseEqExpr());
        }
        return left;
    }

    private ParseNode parseEqExpr() {
        ParseNode left = parseRelExpr();
        while (check(EQ_OP) || check(NEQ_OP)) {
            Token op = advance();
            left = binary(op, left, parseRelExpr());
        }
        return left;
    }

    private ParseNode parseRelExpr() {
        ParseNode left = parseAddExpr();
        while (check(LT_OP) || check(LTE_OP) || check(GT_OP) || check(GTE_OP) || check(TOUCH_RW)) {
            Token op = advance();
            left = binary(op, left, parseAddExpr());
        }
        return left;
    }

    private ParseNode parseAddExpr() {
        ParseNode left = parseMulExpr();
        while (check(ADD_OP) || check(SUB_OP)) {
            Token op = advance();
            left = binary(op, left, parseMulExpr());
        }
        return left;
    }

    private ParseNode parseMulExpr() {
        ParseNode left = parseUnaryExpr();
        while (check(MUL_OP) || check(DIV_OP) || check(MOD_OP)) {
            Token op = advance();
            left = binary(op, left, parseUnaryExpr());
        }
        return left;
    }

    // Prefix: ! + - ++ -- (right to left). A merged token such as "x++" is not a prefix.
    private ParseNode parseUnaryExpr() {
        Token t = current();
        TokenType type = t.getType();
        if (type == NOT_OP || type == ADD_OP || type == SUB_OP || isPlainIncDec(t)) {
            advance();
            return new ParseNode("UnaryExpr", t).add(parseUnaryExpr());
        }
        return parsePowExpr();
    }

    // PostfixExpr ['**' UnaryExpr]: right-associative, binds tighter than prefix operators.
    private ParseNode parsePowExpr() {
        ParseNode base = parsePostfixExpr();
        if (check(EXP_OP)) {
            Token op = advance();
            return binary(op, base, parseUnaryExpr());
        }
        return base;
    }

    // Primary {Selector} [++ | --]
    // The lexer merges an operand and its ++/-- into one token ("x++", "3++", "health++").
    // Those tokens are split here into operand + operator.
    private ParseNode parsePostfixExpr() {
        if (isMergedIncDec(current())) {
            Token[] parts = splitIncDec(advance());
            return new ParseNode("PostfixExpr", parts[1]).add(operandLeaf(parts[0]));
        }

        ParseNode node = parsePrimary();
        while (true) {
            if (check(ACCESS_DEL)) {
                Token dot = advance();
                if (isMergedIncDec(current())) {                 // obj.member++
                    Token[] parts = splitIncDec(advance());
                    ParseNode access = new ParseNode("MemberAccess", dot)
                            .add(node).add(leaf("Member", parts[0]));
                    return new ParseNode("PostfixExpr", parts[1]).add(access);
                }
                Token member = parseMemberName();
                node = new ParseNode("MemberAccess", dot).add(node).add(leaf("Member", member));
            } else if (check(OPEN_PAREN_DEL)) {
                node = new ParseNode("Call").add(node).add(parseCallArgs());
            } else {
                break;
            }
        }
        if (isPlainIncDec(current())) {
            Token op = advance();
            node = new ParseNode("PostfixExpr", op).add(node);
        }
        return node;
    }

    private ParseNode parsePrimary() {
        Token t = current();
        switch (t.getType()) {
            case INT_LIT:
            case DEC_LIT:
            case STR_LIT:
            case CHAR_LIT:
            case TRUE_KW:
            case FALSE_KW:
                advance();
                return leaf("Literal", t);
            case ID:
                checkScanner(t);
                advance();
                return leaf("Identifier", t);
            case INPUT_RW:
            case WRITE_KW:
            case DESTROY_RW:
            case THIS_RW:
                advance();
                return leaf("Keyword", t);
            case NEW_RW: {
                advance();
                checkScanner(current());
                Token cls = consume(ID, "Expected a class name after new.");
                return new ParseNode("NewExpr", t).add(leaf("Type", cls)).add(parseCallArgs());
            }
            case SUPER_RW:
                // super must be followed by '.'; the member itself is read by the selector loop.
                advance();
                if (!check(ACCESS_DEL)) {
                    throw error(current(), "ACCESS_DEL",
                            "Expected '.' after super.", Category.MISSING_TOKEN);
                }
                return leaf("Keyword", t);
            case OPEN_PAREN_DEL: {
                advance();
                ParseNode inner = parseExpr();
                consume(CLOSE_PAREN_DEL, "Missing ')' to close the parenthesized expression.");
                return new ParseNode("Group").add(inner);
            }
            default:
                throw error(t, "expression", "Expected an expression (operand missing).",
                        Category.UNEXPECTED_TOKEN);
        }
    }

    private Token parseMemberName() {
        switch (current().getType()) {
            case ID:
            case SPAWN_RW:
            case DESTROY_RW:
            case RANK_RW:
            case PAUSE_RW:
            case RESUME_RW:
                return advance();
            default:
                throw error(current(), "member name",
                        "Expected a member name after '.'.", Category.UNEXPECTED_TOKEN);
        }
    }

    // '(' [Expr {',' Expr}] ')'
    private ParseNode parseCallArgs() {
        consume(OPEN_PAREN_DEL, "Missing '(' before the arguments.");
        ParseNode args = new ParseNode("Args");
        if (!check(CLOSE_PAREN_DEL)) {
            args.add(parseExpr());
            while (match(COMMA_DEL)) {
                args.add(parseExpr());
            }
            if (!check(CLOSE_PAREN_DEL)) {
                throw error(current(), "COMMA_DEL or CLOSE_PAREN_DEL",
                        "Expected ',' or ')' in the argument list.", Category.UNEXPECTED_TOKEN);
            }
        }
        consume(CLOSE_PAREN_DEL, "Missing ')' to close the argument list.");
        return args;
    }

    private ParseNode binary(Token op, ParseNode left, ParseNode right) {
        return new ParseNode("BinaryExpr", op).add(left).add(right);
    }

    // =====================================================================
    // Merged ++ / -- tokens
    // =====================================================================

    // "++" or "--" alone.
    private static boolean isPlainIncDec(Token t) {
        return (t.getType() == UNARY_INC || t.getType() == UNARY_DEC) && t.getLexeme().length() == 2;
    }

    // Operand and operator in one token, e.g. "x++".
    private static boolean isMergedIncDec(Token t) {
        return (t.getType() == UNARY_INC || t.getType() == UNARY_DEC) && t.getLexeme().length() > 2;
    }

    // Splits "x++" into an operand token and an operator token with correct columns.
    private static Token[] splitIncDec(Token t) {
        String lexeme = t.getLexeme();
        String operand = lexeme.substring(0, lexeme.length() - 2);
        String op = lexeme.substring(lexeme.length() - 2);
        TokenType operandType = ID;
        if (Character.isDigit(operand.charAt(0))) {
            operandType = operand.indexOf('.') >= 0 ? DEC_LIT : INT_LIT;
        }
        return new Token[] {
                new Token(operand, operandType, t.getLine(), t.getColumn()),
                new Token(op, t.getType(), t.getLine(), t.getColumn() + operand.length())
        };
    }

    private static ParseNode operandLeaf(Token operand) {
        return leaf(operand.getType() == ID ? "Identifier" : "Literal", operand);
    }

    // =====================================================================
    // Token helpers
    // =====================================================================

    private Token current() {
        return tokens.get(pos);
    }

    private Token peek(int offset) {
        return tokens.get(Math.min(pos + offset, tokens.size() - 1));
    }

    private Token previous() {
        return tokens.get(Math.max(pos - 1, 0));
    }

    private boolean isAtEnd() {
        return current().getType() == EOF;
    }

    // Returns the current token and moves forward (never past EOF).
    private Token advance() {
        Token t = current();
        if (!isAtEnd()) {
            pos++;
        }
        return t;
    }

    private boolean check(TokenType type) {
        return current().getType() == type;
    }

    private boolean match(TokenType type) {
        if (check(type)) {
            advance();
            return true;
        }
        return false;
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) {
            return advance();
        }
        throw error(current(), type.name(), message, Category.MISSING_TOKEN);
    }

    private static ParseNode leaf(String kind, Token token) {
        return new ParseNode(kind, token);
    }

    private boolean isDeclarationStart() {
        TokenType t = current().getType();
        return isDataType(t) || (t == ID && peek(1).getType() == ID);
    }

    private static boolean isDataType(TokenType t) {
        return t == BOOL_DT || t == CHAR_DT || t == DOUBLE_DT
                || t == FLOAT_DT || t == INT_DT || t == STRING_DT;
    }

    private static boolean isModifier(TokenType t) {
        return t == PUBLIC_RW || t == PRIVATE_RW || t == PROTECTED_RW
                || t == STATIC_RW || t == ABSTRACT_RW;
    }

    private static boolean isAssignOp(TokenType t) {
        return t == ASSIGN_OP || t == ADD_ASSIGN_OP || t == SUB_ASSIGN_OP
                || t == MUL_ASSIGN_OP || t == DIV_ASSIGN_OP || t == MOD_ASSIGN_OP
                || t == LIVE_ASSIGN_OP;
    }

    // =====================================================================
    // Error handling
    // =====================================================================

    // Parses items until '}' or EOF. A syntax error propagates and stops the parse.
    private void parseItems(ParseNode parent, Rule rule) {
        while (!check(CLOSE_BLOCK_DEL) && !isAtEnd()) {
            parent.add(rule.parse());
        }
    }

    // Records the syntax error and returns the exception that stops parsing.
    // 'found' is always the current token. For a missing token, and at EOF, the
    // reported position is just after the previous token (its line, never an invented one).
    // Any other error is reported at the found token itself.
    private ParseException error(Token found, String expected, String message, Category category) {
        Category cat = category;
        String description = message;
        boolean atEof = found.getType() == EOF;
        if (atEof) {
            cat = Category.UNEXPECTED_EOF;
            description = "Unexpected end of file. " + message;
        }

        int line = found.getLine();
        int column = found.getColumn();
        if ((atEof || category == Category.MISSING_TOKEN) && pos > 0) {
            Token prev = previous();
            line = prev.getLine();
            column = prev.getColumn() + prev.getLexeme().length();
        }

        errors.add(new SyntaxError(cat, description, found, expected, line, column));
        return new ParseException();
    }
}
