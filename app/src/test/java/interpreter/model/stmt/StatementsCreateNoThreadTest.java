package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Only fork creates a thread: every statement of A2-A4 returns Optional.empty(). */
class StatementsCreateNoThreadTest {
    @TempDir
    Path dir;

    private PrgState state;

    @BeforeEach
    void setUp() throws MyException {
        state = PrgState.of(new NopStmt());
        state.getExeStack().pop();
    }

    private void assertNoThread(IStmt stmt) throws MyException {
        assertTrue(stmt.execute(state).isEmpty(), stmt + " must not create a thread");
    }

    private static ValueExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    @Test
    void theStatementsOfA2ReturnEmpty() throws MyException {
        assertNoThread(new NopStmt());
        assertNoThread(new VarDeclStmt("v", new IntType()));
        assertNoThread(new AssignStmt("v", num(1)));
        assertNoThread(new PrintStmt(new VarExp("v")));
        assertNoThread(new CompStmt(new NopStmt(), new NopStmt()));
        assertNoThread(new IfStmt(new ValueExp(new BoolValue(true)), new NopStmt(), new NopStmt()));
    }

    @Test
    void theFileStatementsOfA3ReturnEmpty() throws Exception {
        Path f = dir.resolve("numbers.in");
        Files.writeString(f, "7\n");
        var name = new ValueExp(new StringValue(f.toString()));
        assertNoThread(new VarDeclStmt("x", new IntType()));
        assertNoThread(new OpenRFileStmt(name));
        assertNoThread(new ReadFileStmt(name, "x"));
        assertNoThread(new CloseRFileStmt(name));
    }

    @Test
    void theHeapAndWhileStatementsOfA4ReturnEmpty() throws MyException {
        assertNoThread(new VarDeclStmt("r", new RefType(new IntType())));
        assertNoThread(new NewStmt("r", num(5)));
        assertNoThread(new WriteHeapStmt("r", num(6)));
        assertNoThread(new WhileStmt(new ValueExp(new BoolValue(false)), new NopStmt()));   // false: no loop
        assertNoThread(new WhileStmt(new ValueExp(new BoolValue(true)), new NopStmt()));    // true: pushes itself
    }
}
