package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.repository.IRepository;

public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    public PrgState oneStep(PrgState state) throws MyException {
        state.oneStep();            // no statement creates a thread yet: the result is always empty
        return state;
    }

    public void allStep() throws MyException {
        PrgState prg = repo.getPrgList().getFirst();     // still one thread: A5's scheduler replaces this
        repo.logPrgStateExec(prg);
        display(prg);
        while (!prg.getExeStack().isEmpty()) {
            oneStep(prg);
            repo.logPrgStateExec(prg);
            collectGarbage(prg);
            repo.logPrgStateExec(prg);
            display(prg);
        }
    }

    private void collectGarbage(PrgState prg) {
        prg.getHeap().setContent(GarbageCollector.safeGarbageCollector(
                GarbageCollector.getAddrFromSymTable(prg.getSymTable().toMap().values()),
                prg.getHeap().getContent()));
    }

    private void display(PrgState prg) {
        if (displayFlag) {
            System.out.println(prg);
            System.out.println("----------------------------------------");
        }
    }
}
