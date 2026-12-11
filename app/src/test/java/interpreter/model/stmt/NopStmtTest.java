package interpreter.model.stmt;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NopStmtTest extends StatementTestBase {
    @Test
    void leavesTheStateUnchanged() {
        assertTrue(new NopStmt().execute(state).isEmpty(), "nop creates no thread");
        assertTrue(state.getExeStack().isEmpty());
        assertEquals("{}", state.getSymTable().toString());
        assertEquals(0, state.getOut().size());
    }
}
