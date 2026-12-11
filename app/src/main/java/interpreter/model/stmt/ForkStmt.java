package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.adt.MyStack;

import java.util.Optional;

/**
 * S14: fork(stmt) starts a new thread that runs stmt.
 * <p>
 * The parent keeps running with the rest of its stack. The child is a NEW program state:
 * its own ExeStack (just stmt) and a COPY of the SymTable (a later change of a variable in one thread
 * is not seen by the other); the Heap, FileTable and Out are the SAME objects in both threads.
 */
public record ForkStmt(IStmt stmt) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        PrgState child = new PrgState(new MyStack<>(),
                state.getSymTable().copy(),     // a copy: not shared
                state.getOut(),                 // shared
                state.getFileTable(),           // shared
                state.getHeap(),                // shared
                stmt);                          // the program of the child
        return Optional.of(child);
    }

    @Override
    public String toString() {
        return "fork(" + stmt + ")";
    }
}
