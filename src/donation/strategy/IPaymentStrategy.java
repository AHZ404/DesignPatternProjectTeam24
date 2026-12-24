package donation.strategy;

import java.io.Serializable;

/** DESIGN PATTERN: Strategy (Strategy interface). Each payment method is one interchangeable algorithm. */
public interface IPaymentStrategy extends Serializable {
    boolean processPayment(double amount);
    String getMethodName();
}
