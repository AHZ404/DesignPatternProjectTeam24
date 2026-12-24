package donation.strategy;

/** DESIGN PATTERN: Strategy (Concrete Strategy): check. */
public class CheckPayment implements IPaymentStrategy {
    private static final long serialVersionUID = 1L;
    private String checkNumber;
    private String bankName;

    private CheckPayment() { } // for Jackson

    public CheckPayment(String checkNumber, String bankName) {
        if (checkNumber == null || checkNumber.isBlank() || bankName == null || bankName.isBlank())
            throw new IllegalArgumentException("Enter the check number and bank name.");
        this.checkNumber = checkNumber;
        this.bankName = bankName;
    }

    public String getCheckNumber() { return checkNumber; }
    public String getBankName() { return bankName; }

    @Override
    public boolean processPayment(double amount) {
        System.out.println("Processing check payment of $" + amount + " [Check #: " + checkNumber + ", Bank: " + bankName + "]");
        return true;
    }

    @Override
    public String getMethodName() { return "Check"; }
}
