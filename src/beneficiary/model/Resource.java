package beneficiary.model;

import java.io.Serializable;
import java.math.BigDecimal;

public final class Resource implements Serializable {
    private static final long serialVersionUID = 1L;
    /** Category of donated money. Its stock is counted in cents. */
    public static final String MONEY = "FINANCIAL_CENTS";

    private int id, stock;
    private String name, category;

    public Resource() { } // Jackson default constructor

    public Resource(
            int id,
            String name,
            String category,
            int stock) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.stock = stock;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getStock() { return stock; }

    public boolean money() { return MONEY.equals(category); }

    /** Shows a stock quantity to the user: "$50.00" for money, "50" for items. */
    public String format(int quantity) {
        return money() ? String.format("$%.2f", quantity / 100.0) : String.valueOf(quantity);
    }

    /** Reads a quantity typed by the user. The opposite of format(). */
    public int parse(String text) {
        try {
            BigDecimal value = new BigDecimal(text.trim());
            return money() ? value.movePointRight(2).intValueExact() : value.intValueExact();
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new IllegalArgumentException(money() ? "Enter an amount such as 25.50." : "Enter a whole number.");
        }
    }

    @Override
    public String toString() { return name + " (available: " + format(stock) + ")"; }
}
