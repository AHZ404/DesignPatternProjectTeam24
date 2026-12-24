package donation.decorator;

import donation.strategy.IPaymentStrategy;

/** DESIGN PATTERN: Decorator (Concrete Decorator). The donor also pays the 3% card fee, so the charity gets the full amount. */
public class FeeCoveredPayment extends PaymentDecorator {
    private static final long serialVersionUID = 1L;
    public static final double FEE_RATE = 0.03;

    private FeeCoveredPayment() { } // for Jackson

    public FeeCoveredPayment(IPaymentStrategy wrapped) {
        super(wrapped);
    }

    @Override
    public boolean processPayment(double amount) {
        double fee = Math.round(amount * FEE_RATE * 100) / 100.0;
        System.out.println("Donor covers processing fee of $" + fee);
        return super.processPayment(amount + fee); // charge amount + fee through the wrapped payment
    }

    @Override
    public String getMethodName() {
        return super.getMethodName() + " (+3% fee covered)";
    }
}
