package interpreter.model;

import interpreter.exceptions.ADTException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.exp.ValueExp;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class PrgStateTest {
    @Test
    void ofCreatesEmptyStructuresWithTheProgramOnTheStack() throws ADTException {
        IStmt program = new NopStmt();
        PrgState state = PrgState.of(program);

        assertSame(program, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
        assertTrue(state.getSymTable().toMap().isEmpty());
        assertEquals(0, state.getOut().size());
        assertTrue(state.getFileTable().toMap().isEmpty());
        assertTrue(state.getHeap().getContent().isEmpty());
        assertSame(program, state.getOriginalProgram());
    }

    @Test
    void everyStateGetsItsOwnHeap() {
        PrgState a = PrgState.of(new NopStmt());
        PrgState b = PrgState.of(new NopStmt());
        a.getHeap().allocate(new IntValue(1));
        assertTrue(b.getHeap().getContent().isEmpty());
    }

    @Test
    void theLogStringHasAHeapSectionAfterTheFileTable() {
        PrgState state = PrgState.of(new NopStmt());
        String log = state.toLogString();
        assertTrue(log.indexOf("FileTable:") < log.indexOf("Heap:"));
        assertTrue(log.endsWith("Heap:\n"));
    }

    @Test
    void theLogStringListsTheHeapSortedByAddress() {
        PrgState state = PrgState.of(new NopStmt());
        for (int i = 1; i <= 12; i++) {                      // hash order differs from numeric order
            state.getHeap().allocate(i == 2 ? new RefValue(1, new IntType()) : new IntValue(i * 10));
        }
        String heapPart = state.toLogString().substring(state.toLogString().indexOf("Heap:"));
        assertTrue(heapPart.startsWith("Heap:\n1 --> 10\n2 --> (1, int)\n3 --> 30\n"));
        assertTrue(heapPart.endsWith("11 --> 110\n12 --> 120\n"));
    }

    @Test
    void theConsoleStringShowsTheHeap() {
        PrgState state = PrgState.of(new NopStmt());
        state.getHeap().allocate(new IntValue(20));
        assertTrue(state.toString().endsWith("Heap:      {1 -> 20}"));
    }

    // ---------- A5: a program state is a thread ----------

    @Test
    void everyStateGetsADistinctId() {
        PrgState a = PrgState.of(new NopStmt());
        PrgState b = PrgState.of(new NopStmt());
        assertNotEquals(a.getId(), b.getId());
    }

    @Test
    void idsAreDistinctEvenWhenStatesAreCreatedAtTheSameTime() throws Exception {
        int n = 2_000;
        Set<Integer> ids = ConcurrentHashMap.newKeySet();
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < n; i++) {
                executor.submit(() -> ids.add(PrgState.of(new NopStmt()).getId()));
            }
        }                                                   // waits for all the tasks
        assertEquals(n, ids.size(), "two states got the same id");
    }

    @Test
    void aStateWithAProgramOnTheStackIsNotCompleted() {
        assertTrue(PrgState.of(new NopStmt()).isNotCompleted());
    }

    @Test
    void aStateWithAnEmptyStackIsCompleted() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.oneStep();
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepExecutesExactlyOneStatement() throws MyException {
        PrgState state = PrgState.of(new CompStmt(new NopStmt(), new PrintStmt(new ValueExp(new IntValue(1)))));
        assertTrue(state.oneStep().isEmpty());              // popped the compound, pushed its two parts
        assertEquals(2, state.getExeStack().toList().size());
        assertEquals(0, state.getOut().size(), "the print has not run yet");
    }

    @Test
    void oneStepOnAnEmptyStackThrows() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.oneStep();
        var ex = assertThrows(StatementException.class, state::oneStep);
        assertEquals("program state stack is empty", ex.getMessage());
    }

    @Test
    void theIdIsTheFirstLineOfTheLogStringAndOfTheConsoleString() {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.toLogString().startsWith("Id: " + state.getId() + "\nExeStack:\n"));
        assertTrue(state.toString().startsWith("Id:        " + state.getId() + "\nExeStack:  "));
    }
}
