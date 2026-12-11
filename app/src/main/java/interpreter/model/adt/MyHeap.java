package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import interpreter.model.value.IValue;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class MyHeap implements IHeap {
    // Shared by all the threads of a program: every method is synchronized, one thread at a time.
    private Map<Integer, IValue> heap = new HashMap<>();
    private int nextFree = 1;

    @Override
    public synchronized int allocate(IValue value) {
        int address = nextFree++;
        heap.put(address, value);
        return address;
    }

    @Override
    public synchronized IValue get(int address) throws ADTException {
        if (!heap.containsKey(address)) {
            throw new ADTException("address " + address + " is not in the heap");
        }
        return heap.get(address);
    }

    @Override
    public synchronized void update(int address, IValue value) throws ADTException {
        if (!heap.containsKey(address)) {
            throw new ADTException("address " + address + " is not in the heap");
        }
        heap.put(address, value);
    }

    @Override
    public synchronized boolean isDefined(int address) {
        return heap.containsKey(address);
    }

    @Override
    public synchronized Map<Integer, IValue> getContent() {
        return Map.copyOf(heap);
    }

    @Override
    public synchronized void setContent(Map<Integer, IValue> content) {
        heap = new HashMap<>(content);
    }

    @Override
    public synchronized String toString() {
        return new TreeMap<>(heap).entrySet().stream()
                .map(e -> e.getKey() + " -> " + e.getValue())
                .collect(Collectors.joining(", ", "{", "}"));
    }
}
