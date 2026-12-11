package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.adt.IHeap;
import interpreter.repository.IRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * The scheduler. A toy program is a list of threads (PrgStates). The execution proceeds in ROUNDS:
 * remove the completed threads, collect garbage, then execute ONE step of every remaining thread
 * in parallel. The threads that fork created in a round take part from the next round on.
 */
public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;
    private ExecutorService executor;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    /** Keeps only the threads that still have something to execute. The result is a mutable list. */
    List<PrgState> removeCompletedPrg(List<PrgState> inPrgList) {
        return inPrgList.stream()
                .filter(PrgState::isNotCompleted)
                .collect(Collectors.toList());
    }

    /** One round: one step of every thread, in parallel, then the new threads are added to the list. */
    void oneStepForAllPrg(List<PrgState> prgList) throws MyException, InterruptedException {
        for (PrgState prg : prgList) {
            repo.logPrgStateExec(prg);                              // before the step
        }

        List<Callable<Optional<PrgState>>> callList = prgList.stream()
                .map(p -> (Callable<Optional<PrgState>>) p::oneStep)
                .toList();

        List<PrgState> newPrgList = new ArrayList<>();
        for (Future<Optional<PrgState>> future : executor.invokeAll(callList)) {   // waits for all of them
            try {
                future.get().ifPresent(newPrgList::add);            // did the thread fork a new one?
            } catch (ExecutionException e) {                        // a statement failed in a worker thread
                if (e.getCause() instanceof MyException me) {
                    throw me;
                }
                throw new MyException("unexpected error: " + e.getCause());
            }
        }
        prgList.addAll(newPrgList);                                 // the new threads

        for (PrgState prg : prgList) {
            repo.logPrgStateExec(prg);                              // after the step
            display(prg);
        }
        repo.setPrgList(prgList);
    }

    public void allStep() throws MyException, InterruptedException {
        executor = Executors.newFixedThreadPool(2);
        try {
            List<PrgState> prgList = removeCompletedPrg(repo.getPrgList());
            prgList.forEach(this::display);                         // the initial state
            while (!prgList.isEmpty()) {
                collectGarbage(prgList);
                oneStepForAllPrg(prgList);
                prgList = removeCompletedPrg(repo.getPrgList());
            }
        } finally {
            executor.shutdownNow();                                 // also after an error
        }
    }

    /**
     * There is ONE heap but several SymTables: a location is reachable if it can be reached from the
     * SymTable of ANY thread. Called between two rounds, when no worker thread is running.
     */
    private void collectGarbage(List<PrgState> prgList) {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(prgList.stream()
                .flatMap(p -> p.getSymTable().toMap().values().stream())
                .toList());                                         // the values of ALL SymTables
        IHeap heap = prgList.getFirst().getHeap();                  // shared by all threads
        heap.setContent(GarbageCollector.safeGarbageCollector(roots, heap.getContent()));
    }

    private void display(PrgState prg) {
        if (displayFlag) {
            System.out.println(prg);
            System.out.println("----------------------------------------");
        }
    }
}
