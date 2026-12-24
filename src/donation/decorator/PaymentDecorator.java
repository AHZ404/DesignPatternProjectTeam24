package donation.decorator;

import donation.strategy.IPaymentStrategy;

/** DESIGN PATTERN: Decorator (Decorator). Wraps any payment strategy and passes the calls through to it. */
public abstract class PaymentDecorator implements IPaymentStrategy {
    private static final long serialVersionUID = 1L;
    protected IPaymentStrategy wrapped;

    protected PaymentDecorator() { } // for Jackson

    protected PaymentDecorator(IPaymentStrategy wrapped) {
        this.wrapped = wrapped;
    }

    public IPaymentStrategy getWrapped() { return wrapped; }

    @Override
    public boolean processPayment(double amount) { return wrapped.processPayment(amount); }

    @Override
    public String getMethodName() { return wrapped.getMethodName(); }
}
