package donation.strategy;

/** DESIGN PATTERN: Strategy (Concrete Strategy): debit card. */
public class DebitCardPayment implements IPaymentStrategy {
    private static final long serialVersionUID = 1L;
    private String transactionId;

    private DebitCardPayment() { } // for Jackson

    public DebitCardPayment(String transactionId) {
        if (transactionId == null || transactionId.isBlank())
            throw new IllegalArgumentException("Enter a card transaction ID.");
        this.transactionId = transactionId;
    }

    public String getTransactionId() {
        return transactionId;
    }

    @Override
    public boolean processPayment(double amount) {
        System.out.println("Processing debit card payment of $" + amount + " [TxID: " + transactionId + "]");
        return true;
    }

    @Override
    public String getMethodName() {
        return "Debit Card";
    }
}
