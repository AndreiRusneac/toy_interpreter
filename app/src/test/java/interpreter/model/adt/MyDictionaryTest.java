package interpreter.model.adt;

import interpreter.exceptions.ADTException;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MyDictionaryTest {
    private IDictionary<String, Integer> dict;

    @BeforeEach
    void setUp() {
        dict = new MyDictionary<>();
    }

    @Test
    void putThenLookupReturnsTheValue() throws ADTException {
        dict.put("a", 5);
        assertTrue(dict.isDefined("a"));
        assertEquals(5, dict.lookup("a"));
    }

    @Test
    void missingKeyIsNotDefined() {
        assertFalse(dict.isDefined("a"));
    }

    @Test
    void updateReplacesTheValue() throws ADTException {
        dict.put("a", 5);
        dict.update("a", 7);
        assertEquals(7, dict.lookup("a"));
    }

    @Test
    void lookupOfMissingKeyThrows() {
        assertThrows(ADTException.class, () -> dict.lookup("a"));
    }

    @Test
    void updateOfMissingKeyThrows() {
        assertThrows(ADTException.class, () -> dict.update("a", 1));
    }

    @Test
    void removeDeletesTheKey() throws ADTException {
        dict.put("a", 5);
        dict.remove("a");
        assertFalse(dict.isDefined("a"));
    }

    @Test
    void removeOfMissingKeyThrows() {
        assertThrows(ADTException.class, () -> dict.remove("a"));
    }

    @Test
    void toMapContainsTheEntries() {
        dict.put("a", 1);
        dict.put("b", 2);
        assertEquals(Map.of("a", 1, "b", 2), dict.toMap());
    }

    @Test
    void toMapIsReadOnly() {
        dict.put("a", 1);
        assertThrows(UnsupportedOperationException.class, () -> dict.toMap().put("b", 2));
    }

    @Test
    void copyHasTheSameEntries() throws ADTException {
        IDictionary<String, Integer> d = new MyDictionary<>();
        d.put("a", 1);
        d.put("b", 2);
        assertEquals(d.toMap(), d.copy().toMap());
    }

    @Test
    void copyIsANewObject() {
        IDictionary<String, Integer> d = new MyDictionary<>();
        assertNotSame(d, d.copy());
    }

    @Test
    void changingTheCopyDoesNotChangeTheOriginal() throws ADTException {
        IDictionary<String, Integer> d = new MyDictionary<>();
        d.put("a", 1);
        IDictionary<String, Integer> copy = d.copy();
        copy.update("a", 99);
        copy.put("b", 2);
        assertEquals(1, d.lookup("a"));
        assertFalse(d.isDefined("b"));
    }

    @Test
    void changingTheOriginalDoesNotChangeTheCopy() throws ADTException {
        IDictionary<String, Integer> d = new MyDictionary<>();
        d.put("a", 1);
        IDictionary<String, Integer> copy = d.copy();
        d.update("a", 99);
        d.remove("a");
        assertEquals(1, copy.lookup("a"));
    }
}
