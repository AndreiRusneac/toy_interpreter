package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ForkStmtTest {
    private PrgState parent;

    @BeforeEach
    void setUp() throws MyException {
        parent = PrgState.of(new NopStmt());
        parent.getExeStack().pop();
        new VarDeclStmt("v", new IntType()).execute(parent);
    }

    private static ValueExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    private PrgState fork(IStmt body) throws MyException {
        return new ForkStmt(body).execute(parent).orElseThrow();
    }

    @Test
    void forkCreatesAChildWithACopyOfTheSymTableAndTheSharedStructures() throws MyException {
        var body = new AssignStmt("v", num(32));

        PrgState child = fork(body);

        assertNotEquals(parent.getId(), child.getId());
        assertSame(parent.getHeap(), child.getHeap());                  // shared
        assertSame(parent.getOut(), child.getOut());                    // shared
        assertSame(parent.getFileTable(), child.getFileTable());        // shared
        assertNotSame(parent.getSymTable(), child.getSymTable());       // a copy
        assertNotSame(parent.getExeStack(), child.getExeStack());       // its own stack

        child.oneStep();                                                // v = 32 in the child
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test
    void theChildStartsWithTheForkedStatementAndNothingElse() throws MyException {
        var body = new PrintStmt(new VarExp("v"));
        PrgState child = fork(body);
        assertEquals(1, child.getExeStack().toList().size());
        assertSame(body, child.getExeStack().toList().getFirst());
        assertTrue(child.isNotCompleted());
        assertSame(body, child.getOriginalProgram());
    }

    @Test
    void forkDoesNotTouchTheParent() throws MyException {
        parent.getExeStack().push(new NopStmt());
        fork(new NopStmt());
        assertEquals(1, parent.getExeStack().toList().size(), "the parent keeps the rest of its stack");
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test
    void theChildStartsWithTheValuesOfTheParentAtTheMomentOfTheFork() throws MyException {
        new AssignStmt("v", num(10)).execute(parent);
        PrgState child = fork(new NopStmt());
        assertEquals(new IntValue(10), child.getSymTable().lookup("v"));
    }

    @Test
    void aChangeInTheParentAfterTheForkIsNotSeenByTheChild() throws MyException {
        new AssignStmt("v", num(10)).execute(parent);
        PrgState child = fork(new NopStmt());
        new AssignStmt("v", num(99)).execute(parent);
        assertEquals(new IntValue(10), child.getSymTable().lookup("v"));
    }

    @Test
    void aVariableDeclaredInTheChildIsNotSeenByTheParent() throws MyException {
        PrgState child = fork(new VarDeclStmt("w", new IntType()));
        child.oneStep();
        assertTrue(child.getSymTable().isDefined("w"));
        assertFalse(parent.getSymTable().isDefined("w"));
    }

    @Test
    void thePrintOfTheChildIsInTheSharedOut() throws MyException {
        new AssignStmt("v", num(7)).execute(parent);
        PrgState child = fork(new PrintStmt(new VarExp("v")));
        child.oneStep();
        assertEquals("{7}", parent.getOut().toString());
    }

    @Test
    void theHeapIsSharedSoANewOfTheChildIsSeenByTheParent() throws MyException {
        new VarDeclStmt("r", new RefType(new IntType())).execute(parent);
        PrgState child = fork(new NewStmt("r", num(22)));
        child.oneStep();
        assertEquals(new IntValue(22), parent.getHeap().get(1));
        assertEquals(new RefValue(1, new IntType()), child.getSymTable().lookup("r"));
        assertEquals(new RefValue(0, new IntType()), parent.getSymTable().lookup("r"),
                "only the heap is shared: the variable r of the parent still holds null");
    }

    @Test
    void aForkInsideAForkCreatesAGrandchildWithItsOwnCopy() throws MyException {
        PrgState child = fork(new ForkStmt(new AssignStmt("v", num(5))));
        PrgState grandchild = child.oneStep().orElseThrow();
        assertEquals(3, java.util.Set.of(parent.getId(), child.getId(), grandchild.getId()).size());
        assertNotSame(child.getSymTable(), grandchild.getSymTable());
        assertSame(parent.getHeap(), grandchild.getHeap());
    }

    @Test
    void everyForkGetsAFreshId() throws MyException {
        assertNotEquals(fork(new NopStmt()).getId(), fork(new NopStmt()).getId());
    }

    @Test
    void forkIsWrittenAsForkOfItsStatement() {
        assertEquals("fork(nop)", new ForkStmt(new NopStmt()).toString());
        assertEquals("fork(fork(nop))", new ForkStmt(new ForkStmt(new NopStmt())).toString());
    }
}
