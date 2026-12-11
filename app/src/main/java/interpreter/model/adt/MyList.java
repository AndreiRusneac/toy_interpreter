package interpreter.model.adt;

import interpreter.exceptions.ADTException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class MyList<T> implements IList<T> {
    private final List<T> list = new ArrayList<>();

    @Override
    public synchronized void add(T v) {
        list.add(v);
    }

    @Override
    public synchronized T get(int index) throws ADTException {
        if (index < 0 || index >= list.size()) {
            throw new ADTException("index " + index + " is out of bounds for a list of size " + list.size());
        }
        return list.get(index);
    }

    @Override
    public synchronized int size() {
        return list.size();
    }

    @Override
    public synchronized List<T> toList() {
        return List.copyOf(list);
    }

    @Override
    public synchronized String toString() {
        return list.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(", ", "{", "}"));
    }
}
