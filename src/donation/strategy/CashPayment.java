package donation.strategy;

/** DESIGN PATTERN: Strategy (Concrete Strategy): cash. */
public class CashPayment implements IPaymentStrategy {
    private static final long serialVersionUID = 1L;

    public CashPayment() {
    }

    @Override
    public boolean processPayment(double amount) {
        System.out.println("Processing cash payment of $" + amount);
        return true;
    }

    @Override
    public String getMethodName() {
        return "Cash";
    }
}
