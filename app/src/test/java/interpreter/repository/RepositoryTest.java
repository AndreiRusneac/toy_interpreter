package interpreter.repository;

import interpreter.exceptions.MyException;
import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryTest {
    @TempDir
    Path dir;

    @Test
    void theRepositoryStartsWithTheMainProgramOnly() {
        PrgState state = PrgState.of(new NopStmt());
        var list = new Repository(state, dir.resolve("log.txt").toString()).getPrgList();
        assertEquals(1, list.size());
        assertSame(state, list.getFirst());
    }

    @Test
    void getPrgListReturnsACopy() {
        var repo = new Repository(PrgState.of(new NopStmt()), dir.resolve("log.txt").toString());
        repo.getPrgList().clear();                         // changing the copy ...
        assertEquals(1, repo.getPrgList().size());         // ... does not change the repository
    }

    @Test
    void setPrgListReplacesTheListWithACopy() {
        var repo = new Repository(PrgState.of(new NopStmt()), dir.resolve("log.txt").toString());
        PrgState a = PrgState.of(new NopStmt());
        PrgState b = PrgState.of(new NopStmt());
        var given = new java.util.ArrayList<>(List.of(a, b));
        repo.setPrgList(given);
        given.clear();                                      // the caller keeps changing its own list
        assertEquals(List.of(a, b), repo.getPrgList());
    }

    @Test
    void everyLoggedStateStartsWithItsId() throws Exception {
        Path log = dir.resolve("log.txt");
        PrgState a = PrgState.of(new NopStmt());
        PrgState b = PrgState.of(new NopStmt());
        var repo = new Repository(a, log.toString());
        repo.logPrgStateExec(a);
        repo.logPrgStateExec(b);
        String text = Files.readString(log);
        assertTrue(text.startsWith("Id: " + a.getId() + "\n"));
        assertTrue(text.contains("\n\nId: " + b.getId() + "\nExeStack:"), "the second state follows the first");
    }

    @Test
    void logWritesTheStateInTheLogFormat() throws Exception {
        Path log = dir.resolve("log.txt");
        PrgState state = PrgState.of(new NopStmt());
        new Repository(state, log.toString()).logPrgStateExec(state);
        assertEquals("Id: " + state.getId() + "\nExeStack:\nnop\nSymTable:\nOut:\nFileTable:\nHeap:\n\n", Files.readString(log));
    }

    @Test
    void unwritableLogFileThrowsRepositoryException() {
        var repo = new Repository(PrgState.of(new NopStmt()), dir.toString());
        assertThrows(RepositoryException.class, () -> repo.logPrgStateExec(PrgState.of(new NopStmt())));
    }

    @Test
    void repositoryExceptionIsAnInterpreterException() {
        assertInstanceOf(MyException.class, new RepositoryException("x"));
    }
}
