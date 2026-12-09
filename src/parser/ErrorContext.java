package parser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lexer.Token;

// Formats one syntax error with its surrounding source lines and a caret.
public final class ErrorContext {

    // Readable names for token types that appear in "Expected" text.
    private static final Map<String, String> FRIENDLY = new HashMap<>();
    private static final Pattern TOKEN_NAME = Pattern.compile("\\b[A-Z][A-Z_]+\\b");

    static {
        FRIENDLY.put("EOS_DEL", "';'");
        FRIENDLY.put("COMMA_DEL", "','");
        FRIENDLY.put("ACCESS_DEL", "'.'");
        FRIENDLY.put("OPEN_PAREN_DEL", "'('");
        FRIENDLY.put("CLOSE_PAREN_DEL", "')'");
        FRIENDLY.put("OPEN_BLOCK_DEL", "'{'");
        FRIENDLY.put("CLOSE_BLOCK_DEL", "'}'");
        FRIENDLY.put("ASSIGN_OP", "'='");
        FRIENDLY.put("LIVE_ASSIGN_OP", "'~='");
        FRIENDLY.put("ID", "an identifier");
        FRIENDLY.put("VOID_RW", "'void'");
        FRIENDLY.put("CLASS_RW", "'class'");
        FRIENDLY.put("ENUM_RW", "'enum'");
        FRIENDLY.put("TRIGGER_RW", "'TRIGGER'");
        FRIENDLY.put("WHILE_KW", "'While'");
    }

    private ErrorContext() {
    }

    // 'source' must be the same text that was given to the Lexer.
    public static String format(String source, SyntaxError error, int number) {
        List<String> lines = splitLines(source);
        int total = lines.size();
        int errLine = error.getLine();
        int errCol = Math.max(1, error.getColumn());

        boolean lineExists = errLine >= 1 && errLine <= total;
        String text = lineExists ? lines.get(errLine - 1) : "";
        boolean hasPrev = errLine - 1 >= 1 && errLine - 1 <= total;
        boolean hasNext = errLine + 1 >= 1 && errLine + 1 <= total;

        int widest = errLine;
        if (hasNext) {
            widest = errLine + 1;
        }
        int width = String.valueOf(widest).length();
        String gutter = spaces(width + 2);

        StringBuilder sb = new StringBuilder();
        sb.append("Syntax Error ").append(number).append("\n\n");

        if (hasPrev) {
            sb.append(numbered(errLine - 1, lines.get(errLine - 2), width)).append('\n');
        }
        sb.append(numbered(errLine, text, width)).append('\n');
        sb.append(caretLine(gutter, text, errCol)).append('\n');

        if (error.isAtEof()) {
            sb.append(gutter).append("Error at end of file (line ").append(errLine)
              .append(", column ").append(errCol).append("):\n");
        } else {
            sb.append(gutter).append("Error at line ").append(errLine)
              .append(", column ").append(errCol).append(":\n");
        }
        sb.append(gutter).append(error.getDescription()).append('\n');

        if (error.getExpected() != null) {
            sb.append(gutter).append("Expected: ").append(friendly(error.getExpected())).append('\n');
        }
        sb.append(gutter).append("Found: ").append(describeFound(error)).append('\n');

        if (hasNext) {
            sb.append('\n').append(numbered(errLine + 1, lines.get(errLine), width)).append('\n');
        }
        return sb.toString();
    }

    // Splits like the Lexer counts lines: "\n", "\r\n" and a lone "\r" each end a line.
    // A leading byte-order mark is removed, as the Lexer does. No extra empty
    // line is added after a final line break.
    private static List<String> splitLines(String source) {
        if (source.startsWith("\uFEFF")) {
            source = source.substring(1);
        }
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int i = 0;
        while (i < source.length()) {
            char ch = source.charAt(i);
            if (ch == '\n') {
                lines.add(current.toString());
                current.setLength(0);
            } else if (ch == '\r') {
                lines.add(current.toString());
                current.setLength(0);
                if (i + 1 < source.length() && source.charAt(i + 1) == '\n') {
                    i++;
                }
            } else {
                current.append(ch);
            }
            i++;
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static String numbered(int lineNumber, String text, int width) {
        return String.format("%" + width + "d  %s", lineNumber, text);
    }

    // Padding copies tabs from the source line so the caret lines up under the error.
    private static String caretLine(String gutter, String text, int column) {
        StringBuilder sb = new StringBuilder(gutter);
        for (int i = 0; i < column - 1; i++) {
            sb.append(i < text.length() && text.charAt(i) == '\t' ? '\t' : ' ');
        }
        sb.append('^');
        return sb.toString();
    }

    // Replaces token type names (EOS_DEL, CLOSE_PAREN_DEL ...) with the characters they stand for.
    private static String friendly(String expected) {
        Matcher m = TOKEN_NAME.matcher(expected);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String replacement = FRIENDLY.get(m.group());
            m.appendReplacement(out, Matcher.quoteReplacement(replacement != null ? replacement : m.group()));
        }
        m.appendTail(out);
        return out.toString();
    }

    // The token the parser met. Its own position is added when it differs from the caret.
    private static String describeFound(SyntaxError error) {
        Token found = error.getFound();
        if (error.isAtEof()) {
            return "end of file";
        }
        String text = "'" + found.getDisplayLexeme() + "' (" + found.getType() + ")";
        if (found.getLine() != error.getLine() || found.getColumn() != error.getColumn()) {
            text += " at line " + found.getLine() + ", column " + found.getColumn();
        }
        return text;
    }

    private static String spaces(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append(' ');
        }
        return sb.toString();
    }
}
