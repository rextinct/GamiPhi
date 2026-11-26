package lexer;

public enum TokenType {

    // -- A. Literals
    INT_LIT,
    DEC_LIT,
    STR_LIT,
    CHAR_LIT,

    // -- B. Operators
    ASSIGN_OP,              // =
    ADD_ASSIGN_OP,          // +=
    SUB_ASSIGN_OP,          // -=
    MUL_ASSIGN_OP,          // *=
    DIV_ASSIGN_OP,          // /=
    MOD_ASSIGN_OP,          // %=
    LIVE_ASSIGN_OP,         // ~=

    ADD_OP,                 // +
    SUB_OP,                 // -
    MUL_OP,                 // *
    DIV_OP,                 // /
    MOD_OP,                 // %
    EXP_OP,                 // **

    UNARY_INC,              // ++
    UNARY_DEC,              // --

    NOT_OP,                 // !
    AND_OP,                 // &&
    OR_OP,                  // ||

    EQ_OP,                  // ==
    NEQ_OP,                 // !=
    LT_OP,                  // <
    GT_OP,                  // >
    LTE_OP,                 // <=
    GTE_OP,                 // >=

    // -- C. Delimiters
    EOS_DEL,                // ;
    COMMA_DEL,              // ,
    ACCESS_DEL,             // .
    OPEN_PAREN_DEL,         // (
    CLOSE_PAREN_DEL,        // )
    OPEN_LIST_DEL,          // [
    CLOSE_LIST_DEL,         // ]
    OPEN_BLOCK_DEL,         // {
    CLOSE_BLOCK_DEL,        // }

    // -- D. Keywords (case-sensitive)
    MARK_KW,                // Mark
    BOOL_DT,                // Bool
    CHAR_DT,                // Char
    DOUBLE_DT,              // Double
    FLOAT_DT,               // Float
    INT_DT,                 // Int
    STRING_DT,              // String
    TRUE_KW,                // True
    FALSE_KW,               // False
    FOR_KW,                 // For
    DO_KW,                  // Do
    WHILE_KW,               // While
    BREAK_KW,               // Break
    CONTINUE_KW,            // Continue
    IF_KW,                  // If
    ELSE_KW,                // Else
    PRINT_KW,               // Print
    WRITE_KW,               // Write
    RETURN_KW,              // Return
    SWITCH_KW,              // Switch
    CASE_KW,                // Case

    // -- E. Reserved words
    ENTITY_RW,              // ENTITY
    COMP_RW,                // COMP
    BEHAVIOR_RW,            // BEHAVIOR
    USE_RW,                 // USE
    ADD_RW,                 // ADD
    SPAWN_RW,               // SPAWN
    DESTROY_RW,             // DESTROY
    RANK_RW,                // RANK
    SPOTLIGHT_RW,           // SPOTLIGHT
    SCENE_RW,               // SCENE
    LOAD_RW,                // LOAD
    KEEP_RW,                // KEEP
    OVER_RW,                // OVER
    BACK_RW,                // BACK
    WHEN_RW,                // WHEN
    TOUCH_RW,               // TOUCH
    INPUT_RW,               // INPUT
    TRIGGER_RW,             // TRIGGER
    TRIGGER_ON_RW,          // TRIGGER_ON
    AFTER_RW,               // AFTER
    SECONDS_RW,             // SECONDS
    WAIT_RW,                // WAIT
    PAUSE_RW,               // PAUSE
    RESUME_RW,              // RESUME
    PARALLEL_RW,            // PARALLEL
    SPAN_RW,                // SPAN

    PUBLIC_RW,              // public
    PRIVATE_RW,             // private
    PROTECTED_RW,           // protected
    VOID_RW,                // void
    ABSTRACT_RW,            // abstract
    CLASS_RW,               // class
    ENUM_RW,                // enum
    EXTENDS_RW,             // extends
    IMPLEMENTS_RW,          // implements
    INTERFACE_RW,           // interface
    NATIVE_RW,              // native
    NEW_RW,                 // new
    STATIC_RW,              // static
    SUPER_RW,               // super
    THIS_RW,                // this
    ASSERT_RW,              // assert
    CATCH_RW,               // catch
    FINALLY_RW,             // finally
    THROW_RW,               // throw
    THROWS_RW,              // throws
    TRY_RW,                 // try
    IMPORT_RW,              // import
    PACKAGE_RW,             // package

    // -- F. Identifier
    ID,                     // user-defined name, max 16 characters

    // -- G. Control tokens
    EOF,                    // end of source code
    ERROR                   // invalid or unrecognized lexeme
}