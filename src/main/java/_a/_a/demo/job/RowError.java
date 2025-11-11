package _a._a.demo.job;

public class RowError {
    private final long rowNumber;
    private final String rawRow;
    private final String message;

    public RowError(long rowNumber, String rawRow, String message) {
        this.rowNumber = rowNumber;
        this.rawRow = rawRow;
        this.message = message;
    }

    public long getRowNumber() { return rowNumber; }
    public String getRawRow() { return rawRow; }
    public String getMessage() { return message; }
}
