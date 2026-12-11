package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.model.value.StringValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ControllerTest {
    @TempDir
    Path dir;

    private Path log() {
        return dir.resolve("log.txt");
    }

    private Controller controllerFor(PrgState state) {
        return new Controller(new Repository(state, log().toString()), false); // display off
    }

    private PrgState run(IStmt program) throws Exception {
        PrgState state = PrgState.of(program);
        controllerFor(state).allStep();
        return state;
    }

    private static int count(String text, String part) {
        int n = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) {
            n++;
        }
        return n;
    }



    @Test
    void example1PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals("{2}", state.getOut().toString());
    }

    @Test
    void example2PrintsEighteen() throws Exception {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(18), state.getOut().get(0));
    }

    @Test
    void example3PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals("{2}", state.getOut().toString());
        assertEquals(new BoolValue(true), state.getSymTable().lookup("a"));
    }


    @Test
    void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(2, s.getOut().size());
        assertEquals(new IntValue(15), s.getOut().get(0));
        assertEquals(new IntValue(50), s.getOut().get(1));
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExampleWithAnEmptyFilePrintsZeroTwice() throws Exception {
        Path in = dir.resolve("empty.in");
        Files.writeString(in, "");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals("{0, 0}", s.getOut().toString());
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExampleWithAMissingFileThrows() {
        String missing = dir.resolve("missing.in").toString();
        assertThrows(StatementException.class, () -> run(Examples.fileExample(missing)));
    }

    @Test
    void fileExampleLogShowsTheOpenFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        run(Examples.fileExample(in.toString()));
        String log = Files.readString(log());
        assertTrue(log.contains("FileTable:\n" + in + "\n"), "the open file appears in the FileTable section");
        assertTrue(log.contains("varf --> " + new StringValue(in.toString())));
    }

    @Test
    void example5PrintsFive() throws Exception {
        PrgState state = run(Examples.EX5);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals("{5}", state.getOut().toString());
    }


    @Test
    void oneStepAppliesExactlyOneRule() throws Exception {
        PrgState state = PrgState.of(Examples.EX1);
        state.oneStep(); // S1 only: the CompStmt is split, nothing is declared yet

        assertTrue(state.getSymTable().toMap().isEmpty());
        assertInstanceOf(VarDeclStmt.class, state.getExeStack().pop());
        assertInstanceOf(CompStmt.class, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void oneStepOnEmptyStackThrows() throws Exception {
        PrgState state = PrgState.of(Examples.EX1);
        controllerFor(state).allStep();

        var ex = assertThrows(StatementException.class, state::oneStep);
        assertEquals("program state stack is empty", ex.getMessage());
    }

    @Test
    void runtimeErrorStopsExecution() {
        // int a; a = true  -> type mismatch
        IStmt bad = new CompStmt(new VarDeclStmt("a", new IntType()),
                new AssignStmt("a", new ValueExp(new BoolValue(true))));
        assertThrows(StatementException.class, () -> run(bad));
    }


    @Test
    void logFileContainsTheFiveSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(log());
        int a = log.indexOf("ExeStack:"), b = log.indexOf("SymTable:"), c = log.indexOf("Out:"),
                d = log.indexOf("FileTable:"), e = log.indexOf("Heap:");
        assertTrue(0 <= a && a < b && b < c && c < d && d < e);
    }

    @Test
    void logHasTwoStatesPerStep() throws Exception {
        run(Examples.EX1);      // 5 steps: a state before and a state after every step
        assertEquals(10, count(Files.readString(log()), "ExeStack:"));
    }

    @Test
    void logShowsTheFinalState() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(log());
        String last = log.substring(log.lastIndexOf("ExeStack:"));
        assertEquals("ExeStack:\nSymTable:\nv --> 2\nOut:\n2\nFileTable:\nHeap:\n", last.strip() + "\n");
    }

    @Test
    void logIsAppendedNotOverwritten() throws Exception {
        run(Examples.EX1);
        run(Examples.EX1);
        assertEquals(20, count(Files.readString(log()), "ExeStack:"));
    }

    @Test
    void logIsWrittenUpToTheError() throws Exception {
        IStmt bad = new CompStmt(new VarDeclStmt("a", new IntType()),
                new AssignStmt("a", new ValueExp(new BoolValue(true))));
        assertThrows(StatementException.class, () -> run(bad));
        // two states for each of the two steps that work, and the 'before' state of the failing step
        assertEquals(5, count(Files.readString(log()), "ExeStack:"));
    }

    // ---------- the A4 examples (Laboratory 7, section 1.4) ----------

    @Test
    void example6AllocatesTwoLocationsAndPrintsTheReferences() throws Exception {
        PrgState s = run(Examples.EX6);
        assertEquals("{1 -> 20, 2 -> (1, int)}", s.getHeap().toString());
        assertEquals(new RefValue(1, new IntType()), s.getSymTable().lookup("v"));
        assertEquals(new RefValue(2, new RefType(new IntType())), s.getSymTable().lookup("a"));
        assertEquals("{(1, int), (2, Ref(int))}", s.getOut().toString());
    }

    @Test
    void example7ReadsThroughOneAndTwoReferences() throws Exception {
        PrgState s = run(Examples.EX7);
        assertEquals("{20, 25}", s.getOut().toString());
        assertEquals("{1 -> 20, 2 -> (1, int)}", s.getHeap().toString());
        assertEquals(new RefValue(1, new IntType()), s.getSymTable().lookup("v"));
        assertEquals(new RefValue(2, new RefType(new IntType())), s.getSymTable().lookup("a"));
    }

    @Test
    void example8WritesTheHeap() throws Exception {
        PrgState s = run(Examples.EX8);
        assertEquals("{20, 35}", s.getOut().toString());
        assertEquals("{1 -> 30}", s.getHeap().toString());
        assertEquals(new RefValue(1, new IntType()), s.getSymTable().lookup("v"));
    }

    @Test
    void example9PrintsTwentyWithTheSafeCollector() throws Exception {
        assertEquals("{20}", run(Examples.EX9).getOut().toString());
    }

    @Test
    void example10CountsDown() throws Exception {
        PrgState s = run(Examples.EX10);
        assertEquals("{4, 3, 2, 1, 0}", s.getOut().toString());
        assertTrue(s.getExeStack().isEmpty());
    }

    // ---------- the garbage collector ----------

    @Test
    void theSafeCollectorKeepsTheLocationThatIsReachableThroughTheHeap() throws Exception {
        PrgState state = run(Examples.EX9);
        assertEquals("{20}", state.getOut().toString());               // rH(rH(a)) still works
        assertEquals("{1 -> 20, 2 -> (1, int), 3 -> 30}", state.getHeap().toString());
    }

    @Test
    void theSafeCollectorKeepsLocationOneInEveryLoggedStateAfterTheLastNew() throws Exception {
        run(Examples.EX9);
        String log = Files.readString(log());
        // after new(v, 30) (the step's 'after' state), then before and after the print
        assertEquals(3, count(log, "Heap:\n1 --> 20\n2 --> (1, int)\n3 --> 30\n"));
    }

    @Test
    void garbageIsRemovedFromTheHeap() throws Exception {
        // Ref int v; new(v, 20); new(v, 30): location 1 is garbage as soon as v points to 2
        var refInt = new RefType(new IntType());
        // The collector runs at the START of every round, so the program needs one more statement
        // (a nop) after the last new: the round of the nop begins with a collection.
        IStmt program = new CompStmt(new VarDeclStmt("v", refInt),
                new CompStmt(new NewStmt("v", new ValueExp(new IntValue(20))),
                        new CompStmt(new NewStmt("v", new ValueExp(new IntValue(30))), new NopStmt())));
        PrgState state = run(program);
        assertEquals("{2 -> 30}", state.getHeap().toString());
        String log = Files.readString(log());
        assertTrue(log.contains("Heap:\n1 --> 20\n2 --> 30\n"), "before the collection");
        assertTrue(log.contains("Heap:\n2 --> 30\n"), "after the collection");
    }

    @Test
    void addressesAreNotReusedAfterACollection() throws Exception {
        var refInt = new RefType(new IntType());
        IStmt program = new CompStmt(new VarDeclStmt("v", refInt),
                new CompStmt(new NewStmt("v", new ValueExp(new IntValue(20))),
                        new CompStmt(new NewStmt("v", new ValueExp(new IntValue(30))),
                                new CompStmt(new NewStmt("v", new ValueExp(new IntValue(40))), new NopStmt()))));
        assertEquals("{3 -> 40}", run(program).getHeap().toString());
    }

    // ---------- A5: the scheduler ----------

    private static ValueExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    private static IStmt seq(IStmt first, IStmt... rest) {
        return rest.length == 0 ? first
                : new CompStmt(first, seq(rest[0], java.util.Arrays.copyOfRange(rest, 1, rest.length)));
    }

    private static final RefType REF_INT = new RefType(new IntType());

    private static java.util.List<Integer> sortedInts(PrgState state) {
        return state.getOut().toList().stream().map(v -> ((IntValue) v).val()).sorted().toList();
    }

    @Test
    void removeCompletedPrgKeepsOnlyTheRunningStates() throws Exception {
        PrgState running1 = PrgState.of(new NopStmt());
        PrgState completed = PrgState.of(new NopStmt());
        completed.oneStep();
        PrgState running2 = PrgState.of(new NopStmt());

        var kept = controllerFor(running1).removeCompletedPrg(java.util.List.of(running1, completed, running2));

        assertEquals(java.util.List.of(running1, running2), kept);
    }

    @Test
    void removeCompletedPrgReturnsAMutableListAndLeavesTheInputAlone() throws Exception {
        PrgState completed = PrgState.of(new NopStmt());
        completed.oneStep();
        var input = java.util.List.of(completed);
        var kept = controllerFor(completed).removeCompletedPrg(input);
        assertTrue(kept.isEmpty());
        kept.add(PrgState.of(new NopStmt()));               // a mutable list: the scheduler adds new threads
        assertEquals(1, input.size());
    }

    @Test
    void example11GivesTheResultOfTheSpecification() throws Exception {
        PrgState main = PrgState.of(Examples.EX11);
        var repo = new Repository(main, log().toString());
        new Controller(repo, false).allStep();

        assertEquals(java.util.List.of(10, 30, 30, 32), sortedInts(main));          // Out {10, 30, 32, 30}
        assertEquals("{1 -> 30}", main.getHeap().toString());
        assertEquals(new IntValue(10), main.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), main.getSymTable().lookup("a"));
        assertTrue(main.getExeStack().isEmpty());

        PrgState child = repo.getPrgList().stream().filter(p -> p != main).findFirst().orElseThrow();
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), child.getSymTable().lookup("a"));
        assertTrue(child.getExeStack().isEmpty());
        assertSame(main.getHeap(), child.getHeap());
        assertSame(main.getOut(), child.getOut());
    }

    @Test
    void theLogOfExample11ShowsTheStatesOfBothThreads() throws Exception {
        PrgState main = PrgState.of(Examples.EX11);
        var repo = new Repository(main, log().toString());
        new Controller(repo, false).allStep();
        PrgState child = repo.getPrgList().stream().filter(p -> p != main).findFirst().orElseThrow();

        String log = Files.readString(log());
        assertTrue(log.contains("Id: " + main.getId() + "\nExeStack:"));
        assertTrue(log.contains("Id: " + child.getId() + "\nExeStack:"));
        assertTrue(log.indexOf("Id: " + main.getId() + "\n") < log.indexOf("Id: " + child.getId() + "\n"),
                "the child appears only after the main thread has forked it");
        // right after the fork the child has only the forked statement, and the heap holds the location
        assertTrue(log.contains("Id: " + child.getId() + "\nExeStack:\n(wH(a, 30); (v = 32; (print(v); print(rH(a)))))\n"
                + "SymTable:\n"));
    }

    @Test
    void aThreadForkedInARoundStartsInTheNextRound() throws Exception {
        // main: fork(print(1)); print(2)   -- the fork step itself must not run the child
        PrgState main = PrgState.of(new CompStmt(new ForkStmt(new PrintStmt(num(1))), new NopStmt()));
        var repo = new Repository(main, log().toString());
        new Controller(repo, false).allStep();
        String log = Files.readString(log());
        // the first two logged states of the child are identical: no step ran between them
        PrgState child = repo.getPrgList().stream().filter(p -> p != main).findFirst().orElseThrow();
        String marker = "Id: " + child.getId() + "\nExeStack:\nprint(1)\n";
        int first = log.indexOf(marker);
        int second = log.indexOf(marker, first + 1);
        assertTrue(first >= 0 && second > first, "the child is logged with its statement still on the stack twice");
    }

    @Test
    void severalForksAllRunAndShareOneOut() throws Exception {
        PrgState main = PrgState.of(seq(
                new ForkStmt(new PrintStmt(num(1))), new ForkStmt(new PrintStmt(num(2))),
                new ForkStmt(new PrintStmt(num(3))), new ForkStmt(new PrintStmt(num(4))),
                new ForkStmt(new PrintStmt(num(5)))));
        new Controller(new Repository(main, log().toString()), false).allStep();
        assertEquals(java.util.List.of(1, 2, 3, 4, 5), sortedInts(main));
    }

    @Test
    void aForkInsideAForkRuns() throws Exception {
        PrgState main = PrgState.of(new ForkStmt(new ForkStmt(new PrintStmt(num(5)))));
        new Controller(new Repository(main, log().toString()), false).allStep();
        assertEquals(java.util.List.of(5), sortedInts(main));
    }

    @Test
    void aForkInsideAWhileCreatesOneThreadPerIteration() throws Exception {
        // int v; v = 3; while (v > 0) { fork(print(v)); v = v - 1 }   -- each child has its own copy of v
        var v = new interpreter.model.exp.VarExp("v");
        IStmt loop = new interpreter.model.stmt.WhileStmt(
                new interpreter.model.exp.RelationalExp(interpreter.model.exp.RelOp.GT, v, num(0)),
                new CompStmt(new ForkStmt(new interpreter.model.stmt.PrintStmt(v)),
                        new AssignStmt("v", new interpreter.model.exp.ArithExp(interpreter.model.exp.ArithOp.SUB, v, num(1)))));
        PrgState main = PrgState.of(seq(new VarDeclStmt("v", new IntType()), new AssignStmt("v", num(3)), loop));
        new Controller(new Repository(main, log().toString()), false).allStep();
        assertEquals(java.util.List.of(1, 2, 3), sortedInts(main));
    }

    @Test
    void anErrorInAChildThreadStopsTheProgramWithTheOriginalException() {
        PrgState main = PrgState.of(new ForkStmt(new AssignStmt("zz", num(1))));       // zz is not declared
        var ex = assertThrows(StatementException.class,
                () -> new Controller(new Repository(main, log().toString()), false).allStep());
        assertTrue(ex.getMessage().contains("zz"), ex.getMessage());
    }

    @Test
    void anUnexpectedErrorInAThreadIsReportedAsAnInterpreterError() {
        IStmt boom = state -> {
            throw new IllegalStateException("boom");
        };
        PrgState main = PrgState.of(boom);
        var ex = assertThrows(MyException.class,
                () -> new Controller(new Repository(main, log().toString()), false).allStep());
        assertTrue(ex.getMessage().startsWith("unexpected error"), ex.getMessage());
        assertTrue(ex.getMessage().contains("boom"), ex.getMessage());
    }

    // ---------- A5: garbage collection with several threads ----------

    @Test
    void aLocationReachableOnlyFromTheSymTableOfAChildThreadIsKept() throws Exception {
        // Ref int a; new(a, 20);
        // fork(nop; nop; print(rH(a)));       -- the child's copy of a points to location 1
        // new(a, 30); nop; nop; nop; nop      -- now the main thread's a points to location 2:
        //                                        location 1 is reachable ONLY from the child's SymTable
        PrgState main = PrgState.of(seq(
                new VarDeclStmt("a", REF_INT),
                new NewStmt("a", num(20)),
                new ForkStmt(seq(new NopStmt(), new NopStmt(),
                        new PrintStmt(new interpreter.model.exp.ReadHeapExp(new interpreter.model.exp.VarExp("a"))))),
                new NewStmt("a", num(30)),
                new NopStmt(), new NopStmt(), new NopStmt(), new NopStmt()));
        new Controller(new Repository(main, log().toString()), false).allStep();
        assertEquals(java.util.List.of(20), sortedInts(main));            // rH(a) in the child still works
    }

    @Test
    void aLocationNoThreadCanReachIsRemovedEvenWithSeveralThreads() throws Exception {
        // the child is long-running, so the collector runs several times while location 1 is garbage
        PrgState main = PrgState.of(seq(
                new VarDeclStmt("a", REF_INT),
                new NewStmt("a", num(20)),
                new NewStmt("a", num(30)),                                  // location 1: garbage
                new ForkStmt(seq(new NopStmt(), new NopStmt(), new NopStmt(), new NopStmt())),
                new NopStmt(), new NopStmt()));
        new Controller(new Repository(main, log().toString()), false).allStep();
        assertEquals("{2 -> 30}", main.getHeap().toString());
    }
}
