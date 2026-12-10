class IncompatibleException extends Exception {
    public IncompatibleException(String message) {
        super(message);
    }
}

class BudgetException extends Exception {
    private final double shortBy;

    public BudgetException(double shortBy) {
        super("Over budget");
        this.shortBy = shortBy;
    }

    public double getShortBy() {
        return shortBy;
    }
}