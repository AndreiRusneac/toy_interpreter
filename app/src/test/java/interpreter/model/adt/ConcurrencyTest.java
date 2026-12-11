package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

/**
 * The heap, the Out list and the file table are shared by all the threads of a program, so their
 * methods are synchronized. Without it these tests lose values - typically not in every run.
 */
class ConcurrencyTest {
    private static final int TASKS = 10_000;

    @Test
    void concurrentAllocationsGetDistinctAddresses() {
        IHeap heap = new MyHeap();
        Set<Integer> addresses = ConcurrentHashMap.newKeySet();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, TASKS).forEach(i ->
                    executor.submit(() -> addresses.add(heap.allocate(new IntValue(i)))));
        }                                                   // waits for all the tasks
        assertEquals(TASKS, addresses.size(), "two allocations got the same address");
        assertEquals(TASKS, heap.getContent().size(), "an allocation was lost");
    }

    @Test
    void concurrentAddsToAListLoseNothing() {
        IList<IValue> out = new MyList<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, TASKS).forEach(i -> executor.submit(() -> out.add(new IntValue(i))));
        }
        assertEquals(TASKS, out.size());
        assertEquals(TASKS, new HashSet<>(out.toList()).size(), "a value was lost or written twice");
    }

    @Test
    void concurrentPutsIntoADictionaryLoseNothing() {
        IDictionary<Integer, IValue> table = new MyDictionary<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, TASKS).forEach(i -> executor.submit(() -> table.put(i, new IntValue(i))));
        }
        assertEquals(TASKS, table.toMap().size());
    }

    @Test
    void readsAndWritesOfTheHeapCanInterleave() throws ADTException {
        IHeap heap = new MyHeap();
        int address = heap.allocate(new IntValue(0));
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, TASKS).forEach(i -> executor.submit(() -> {
                heap.update(address, new IntValue(i));
                return heap.get(address);                   // always a value some thread wrote
            }));
        }
        assertEquals(1, heap.getContent().size());
    }

    private static void assertEquals(Object expected, Object actual) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual, message);
    }
}
