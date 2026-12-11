package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.IExp;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;

import java.io.IOException;
import java.util.Optional;

public record ReadFileStmt(IExp exp, String varName) implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) throws MyException {
        var symTable = state.getSymTable();
        if (!symTable.isDefined(varName)) {
            throw new StatementException("readFile: variable " + varName + " was not declared");
        }
        if (!symTable.lookup(varName).getType().equals(new IntType())) {
            throw new StatementException("readFile: variable " + varName + " is not of type int");
        }
        if (!(exp.eval(symTable, state.getHeap()) instanceof StringValue fileName)) {
            throw new StatementException("readFile: " + exp + " is not a string");
        }
        var fileTable = state.getFileTable();
        if (!fileTable.isDefined(fileName)) {
            throw new StatementException("readFile: " + fileName + " is not open");
        }
        var reader = fileTable.lookup(fileName);
        String line;
        try {
            line = reader.readLine();
        } catch (IOException e) {
            throw new StatementException("readFile: cannot read " + fileName + ": " + e.getMessage());
        }
        int n;
        if (line == null) {
            n = 0;                                  // end of file
        } else {
            try {
                n = Integer.parseInt(line.strip());
            } catch (NumberFormatException e) {
                throw new StatementException("readFile: the line \"" + line + "\" of " + fileName
                        + " is not an integer");
            }
        }
        symTable.update(varName, new IntValue(n));
        return Optional.empty();
    }

    @Override
    public String toString() {
        return "readFile(" + exp + ", " + varName + ")";
    }
}
