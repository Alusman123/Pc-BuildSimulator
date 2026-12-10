interface Priced {
    double getPrice();
    double getPrice(double discountRate);
}

interface Describable {
    String describe();
}

interface Sellable extends Priced, Describable {
}

interface Rateable {
    int MAX_SCORE = 100;

    int getScore();

    default String stars() { 
        int filled = getScore() * 5 / MAX_SCORE;
        return "[" + GameUtil.repeat('*', filled) + GameUtil.repeat('-', 5 - filled) + "]";
    }

    static int clamp(int score) {
        return Math.max(0, Math.min(MAX_SCORE, score));
    }
}

interface Powered {
    int BASE_WATTS = 50;

    int getWatts();

    default String powerLabel() {
        return getWatts() + "W";
    }

    static boolean isHighPower(int watts) {
        return watts >= 120;
    }
}

abstract class Part implements Sellable, Rateable {

    private static int partCount = 0;          

    private String name;                       
    private double price;
    private String brand;

    public Part(String name, double price) {
        this(name, price, "Generic");
    }

    public Part(String name, double price, String brand) {
        this.name = name;
        this.price = price;
        this.brand = brand;
        partCount++;
    }

    public static int getPartCount() {
        return partCount;
    }

    public abstract String getType();
    public String getName()  { return name; }

    public final String getBrand() { return brand; }

    @Override
    public double getPrice() { return price; }

    public void setPrice(double price) throws IllegalArgumentException {
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        this.price = price;
    }

    @Override
    public double getPrice(double discountRate) {
        double discounted = price * (1 - discountRate);
        return discounted;
    }

    public boolean isBudgetFriendly() {
        return price < 3000;
    }
    protected String extraInfo() {
        return "";
    }

    String label() {
        return getType() + ": " + brand + " " + name;
    }

    @Override
    public String describe() {
        return label() + extraInfo();
    }
    public void checkCompatibility(Part other) throws IncompatibleException {
    }
    @Override
    public String toString() {
        return describe() + " - " + GameUtil.formatMoney(price);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Part)) return false;
        Part other = (Part) obj;
        return name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}

abstract class PoweredPart extends Part implements Powered {

    private int watts;

    public PoweredPart(String name, double price, String brand, int watts) {
        super(name, price, brand);
        this.watts = watts;
    }

    @Override
    public int getWatts() {
        return watts;
    }

    @Override
    protected String extraInfo() {
        return " [" + powerLabel() + "]";
    }
}

abstract class Peripheral extends Part {

    private int quality;                       // 1 to 10

    public Peripheral(String name, double price, String brand, int quality) {
        super(name, price, brand);
        this.quality = quality;
    }

    public int getQuality() {
        return quality;
    }
}