package donation.model;

import donation.strategy.IPaymentStrategy;

import java.io.Serializable;
import java.util.Date;

/** DESIGN PATTERN: Strategy (Context). processDonation() lets the chosen payment strategy do the work. */
public class Donation implements Serializable {
    private static final long serialVersionUID = 1L;

    private int donationId;
    private int donorId;
    private double amount;
    private Date donationDate;
    private String status;
    private IPaymentStrategy paymentStrategy;
    private int resourceId; // the inventory record created by this donation

    private Donation() { } // for Jackson

    public Donation(int donationId, int donorId, double amount, Date donationDate, String status, IPaymentStrategy paymentStrategy) {
        this.donationId = donationId;
        this.donorId = donorId;
        this.amount = amount;
        this.donationDate = donationDate;
        this.status = status;
        this.paymentStrategy = paymentStrategy;
    }

    public int getDonationId() { return donationId; }
    public int getDonorId() { return donorId; }
    public double getAmount() { return amount; }
    public Date getDonationDate() { return donationDate; }
    public String getStatus() { return status; }
    public IPaymentStrategy getPaymentStrategy() { return paymentStrategy; }
    public void setPaymentStrategy(IPaymentStrategy paymentStrategy) { this.paymentStrategy = paymentStrategy; }
    public int getResourceId() { return resourceId; }
    public void setResourceId(int id) { resourceId = id; }

    public boolean processDonation() {
        boolean success = paymentStrategy.processPayment(amount);
        status = success ? "COMPLETED" : "FAILED";
        return success;
    }
}
