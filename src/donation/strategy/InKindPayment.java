package donation.strategy;

/** DESIGN PATTERN: Strategy (Concrete Strategy): donated items instead of money. */
public class InKindPayment implements IPaymentStrategy {
    private static final long serialVersionUID = 1L;
    private String itemName;
    private String itemCategory;
    private int unitQuantity;

    private InKindPayment() { } // for Jackson

    public InKindPayment(String itemName, String itemCategory, int unitQuantity) {
        if (itemName == null || itemName.isBlank() || itemCategory == null || itemCategory.isBlank() || unitQuantity <= 0)
            throw new IllegalArgumentException("Enter an item, category and positive quantity.");
        this.itemName = itemName;
        this.itemCategory = itemCategory;
        this.unitQuantity = unitQuantity;
    }

    public String getItemName() { return itemName; }
    public String getItemCategory() { return itemCategory; }
    public int getUnitQuantity() { return unitQuantity; }

    @Override
    public boolean processPayment(double estimatedValue) {
        System.out.println("Processing in-kind donation: " + unitQuantity + "x " + itemName + " (Value: $" + estimatedValue + ")");
        return true;
    }

    @Override
    public String getMethodName() { return "In-Kind"; }
}
