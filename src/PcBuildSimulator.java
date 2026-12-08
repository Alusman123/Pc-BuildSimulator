import java.util.ArrayList;
import java.util.Scanner;

public class PcBuildSimulator {

    private Scanner input = new Scanner(System.in);   // instance variable
    private Player player;
    private Build build;

    public static void main(String[] args) {
        PcBuildSimulator game = new PcBuildSimulator();      // a static method cannot call start() without an object
        game.start();
    }

    public void start() {
        GameUtil.line("PC BUILD SIMULATOR");
        setupPlayer();

        boolean running = true;
        while (running) {
            showMainMenu();
            int choice = GameUtil.readInt(input, "Choose an option: ", 1, 5);
            switch (choice) {
                case 1:
                    pickPart();
                    break;
                case 2:
                    showBuild();
                    break;
                case 3:
                    running = !finishBuild();         // true only when the build is complete
                    break;
                case 4:
                    System.out.println("Solid yung Build Bossing!!, " + player.getName() + "!");
                    running = false;
                    break;
                default:
                    ConceptDemo.run();                // hidden option 5 (not shown in the menu)
                    break;
            }
        }
    }
    
private void setupPlayer() {
    System.out.print("Enter your name (press Enter if Guest) : ");
    String name = input.nextLine().trim();
    System.out.println("-->");

    final double MIN_BUDGET = 10000;   // change this to your cheapest possible build
    final double MAX_BUDGET = 95000;   // budget limit
    double budget = 0;
    boolean valid = false;

    while (!valid) {
        System.out.print("Set your budget: ");
        String text = input.nextLine().trim().toLowerCase().replace(",", "");
        System.out.println("--");

        try {
            // "29k" becomes 29000
            if (text.endsWith("k")) {
                budget = Double.parseDouble(text.substring(0, text.length() - 1)) * 1000;
            } else {
                budget = Double.parseDouble(text);
            }

            if (budget < MIN_BUDGET) {
                System.out.println("Not enough! Please enter at least : " + GameUtil.formatMoney(MIN_BUDGET) + ".");
            } else if (budget > MAX_BUDGET) {
                System.out.println("Over the limit. Maximum budget : " + GameUtil.formatMoney(MAX_BUDGET) + ".");
            } else {
                valid = true;
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input! Please type numbers only 10000 or 10k");
        }
    }

    player = name.isEmpty() ? new Player() : new Player(name);
    player.setBudget(budget);
    build = new Build(player.getBudget());
    System.out.println("Welcome Bossing!, " + player.getName() + "! Budget: "
            + GameUtil.formatMoney(player.getBudget()));
}

    // ---------- Show main menu ----------
    private void showMainMenu() {
        GameUtil.line("BUILD MENU  |  Installed: " + build.getChosenCount() + "/" + Build.TOTAL_SLOTS
                + "  |  Budget Left: " + GameUtil.formatMoney(build.getRemaining()));
        System.out.println("  1. Add a part");
        System.out.println("  2. Show my build");
        System.out.println("  3. Done Building");
        System.out.println("  4. Quit");
    }

    // ---------- Pick a part -> Compatible? -> Within budget? -> Add ----------
     private void pickPart() {
        GameUtil.line("PICK A PART");
        for (int i = 0; i < Build.TOTAL_SLOTS; i++) {
            Part chosen = build.getPart(i);
            String status = (chosen == null) ? "(empty)" : chosen.getName();
            System.out.printf("  %2d. %-12s : %s%n", i + 1, Build.TYPE_NAMES[i], status);
        }
        int type = GameUtil.readInt(input, "Start with which part? (0 = back): ", 0, Build.TOTAL_SLOTS);
        if (type == 0) {
            return;
        }
        int slot = type - 1;

        // keeps asking for the next part automatically until all 10 are chosen
        while (slot < Build.TOTAL_SLOTS) {
            boolean added = chooseForSlot(slot);
            if (!added) {
                return;                                  // player typed 0 -> back to main menu
            }
            slot = nextEmptySlot(slot);
        }
        System.out.println("\n  All 10 parts are chosen! Pick 3. Done Building to see your score.");
    }

    // ---------- Show the options of ONE part and ask until it is added (or cancelled) ----------
    private boolean chooseForSlot(int slot) {
        Part[] options = Catalog.getOptions(slot);
        while (true) {
            System.out.println();
            System.out.println("  Choose your " + Build.TYPE_NAMES[slot].toUpperCase()
                    + "   (Budget left: " + GameUtil.formatMoney(build.getRemaining()) + ")");
            System.out.printf("  %-4s %-12s %-22s %-24s %14s%n", "No.", "Brand", "Name", "Details", "Price");
            System.out.println("  " + GameUtil.repeat('-', 80));
            for (int i = 0; i < options.length; i++) {
                Part p = options[i];
                String prefix = p.getType() + ": " + p.getBrand() + " " + p.getName();
                String details = p.describe().substring(prefix.length()).trim();
                System.out.printf("  %-4s %-12s %-22s %-24s %14s%n",
                        (i + 1) + ".", p.getBrand(), p.getName(), details,
                        GameUtil.formatMoney(p.getPrice()));
            }
            int pick = GameUtil.readInt(input, "Choose a part (0 = back to menu): ", 0, options.length);
            if (pick == 0) {
                return false;
            }
            Part chosen = options[pick - 1];

            try {
                build.addPart(slot, chosen);
                System.out.println("\n  PART ADDED: " + chosen.describe());
                return true;
            } catch (IncompatibleException e) {
                System.out.println("\n  NOT COMPATIBLE: " + e.getMessage() + " Please choose another part.");
            } catch (BudgetException e) {
                System.out.println("\n  NOT ENOUGH BUDGET: " + GameUtil.formatMoney(e.getShortBy())
                        + ". Part not added.");
            }
        }
    }

    // ---------- Find the next part that is still empty ----------
    private int nextEmptySlot(int current) {
        for (int i = current + 1; i < Build.TOTAL_SLOTS; i++) {
            if (build.getPart(i) == null) {
                return i;
            }
        }
        for (int i = 0; i < current; i++) {
            if (build.getPart(i) == null) {
                return i;
            }
        }
        return Build.TOTAL_SLOTS;                        // nothing empty: build is full
    }

    // ---------- Show build ----------
    private void showBuild() {
        GameUtil.line("YOUR BUILD");
        printParts();
        System.out.println("  Build Cost : " + GameUtil.formatMoney(build.getTotalPrice()));
        System.out.println("  Budget left : " + GameUtil.formatMoney(build.getRemaining()));
        System.out.println("  Watts Used   : " + build.getTotalWatts() + "W");
    }

    private void printParts() {
        for (int i = 0; i < Build.TOTAL_SLOTS; i++) {
            Part p = build.getPart(i);
            if (p == null) {
                System.out.println("  " + Build.TYPE_NAMES[i] + ": (not chosen)");
            } else {
                System.out.println("  " + p.stars() + " " + p);
            }
        }
    }

    // ---------- Finish: All 10 parts chosen? ----------
    private boolean finishBuild() {
        if (!build.isComplete()) {
            ArrayList<String> missing = build.getMissingTypes();
            System.out.println("Your build is not complete. Missing parts: " + missing);
            return false;                                    // back to main menu
        }
        GameUtil.line("FINAL BUILD - " + player.getName());
        printParts();
        BuildScore score = build.calculateScore();
        System.out.println();
        System.out.println("  Build Cost : " + GameUtil.formatMoney(build.getTotalPrice()));
        System.out.println("  Watts Used   : " + build.getTotalWatts() + "W");
        System.out.println("  Performance  : " + score.getPartScore() + " / " + Rateable.MAX_SCORE);
        System.out.println("  Money Saved  : +" + score.getBonus());
        System.out.println("  Build Rating : " + score.getTotal() + "  Rate " + score.getRank());
        return true;                                         // End
    }
}

// ============ Priced ============
/** MODULE: Interfaces - an interface can contain overloaded methods. */
interface Priced {
    double getPrice();
    double getPrice(double discountRate);   // overloaded abstract method
}

// ============ Describable ============
/** MODULE: Interfaces - methods are implicitly public and abstract. */
interface Describable {
    String describe();
}

// ============ Sellable ============
/** MODULE: Interfaces - an interface can extend TWO interfaces (Rules in Inheriting an Interface). */
interface Sellable extends Priced, Describable {
}

// ============ Rateable ============
/** MODULE: Interfaces - constant, abstract method, default method, static method. */
interface Rateable {
    int MAX_SCORE = 100;                    // implicitly public static final

    int getScore();                         // abstract

    default String stars() {                // default method
        int filled = getScore() * 5 / MAX_SCORE;
        return "[" + GameUtil.repeat('*', filled) + GameUtil.repeat('-', 5 - filled) + "]";
    }

    static int clamp(int score) {           // static method: call with Rateable.clamp(...)
        return Math.max(0, Math.min(MAX_SCORE, score));
    }
}

// ============ Powered ============
/** MODULE: Interfaces - parts that use electricity. */
interface Powered {
    int BASE_WATTS = 50;                    // fan, drives, board overhead

    int getWatts();

    default String powerLabel() {
        return getWatts() + "W";
    }

    static boolean isHighPower(int watts) {
        return watts >= 120;
    }
}

// ============ IncompatibleException ============
/** MODULE: Designing Methods - checked exception used in "throws" lists. */
class IncompatibleException extends Exception {
    public IncompatibleException(String message) {
        super(message);
    }
}

// ============ BudgetException ============
class BudgetException extends Exception {
    private final double shortBy;

    public BudgetException(double shortBy) {
        super("Over budget");
        this.shortBy = shortBy;
    }

    public double getShortBy() {
        return shortBy;
    }
}

// ============ Part ============
/**
 * MODULES: Abstract Classes, Interfaces (implements TWO), Encapsulation,
 * Constructors (overloading + chaining), Static fields/methods, Overriding Object methods.
 */
abstract class Part implements Sellable, Rateable {

    private static int partCount = 0;          // static: ONE copy shared by all parts

    private String name;                       // encapsulation: private fields
    private double price;
    private String brand;

    public Part(String name, double price) {
        this(name, price, "Generic");          // constructor chaining (fewer -> more params)
    }

    public Part(String name, double price, String brand) {
        this.name = name;
        this.price = price;
        this.brand = brand;
        partCount++;
    }

    public static int getPartCount() {         // static method: no object needed
        return partCount;
    }

    // ---- abstract methods: every concrete subclass must implement them ----
    public abstract String getType();
    // getScore() is inherited from Rateable and stays abstract here

    // ---- accessors (getters) and mutators (setters) ----
    public String getName()  { return name; }

    /** MODULE: Designing Methods - "final" method: a subclass is NOT allowed to override it. */
    public final String getBrand() { return brand; }

    @Override
    public double getPrice() { return price; }

    public void setPrice(double price) throws IllegalArgumentException {
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        this.price = price;
    }

    // overloaded method from Priced; parameter is passed BY VALUE
    @Override
    public double getPrice(double discountRate) {
        double discounted = price * (1 - discountRate);
        return discounted;
    }

    public boolean isBudgetFriendly() {        // boolean getters start with "is"
        return price < 3000;
    }

    // hook method for subclasses (protected: package + subclasses only)
    protected String extraInfo() {
        return "";
    }

    /** MODULE: Access modifiers - package-private (no modifier): only classes in this package can call it. */
    String label() {
        return getType() + ": " + brand + " " + name;
    }

    @Override
    public String describe() {
        return label() + extraInfo();
    }

    // default: no rule. Subclasses override it (same name, parameters, and exception).
    public void checkCompatibility(Part other) throws IncompatibleException {
    }

    // ---- overriding methods of java.lang.Object ----
    @Override
    public String toString() {
        return describe() + " - " + GameUtil.formatMoney(price);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Part)) return false;
        Part other = (Part) obj;               // downcasting from Object
        return name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}

// ============ PoweredPart ============
/** MODULE: Multilevel inheritance (Part -> PoweredPart -> CPU/GPU). Abstract class implementing an interface. */
abstract class PoweredPart extends Part implements Powered {

    private int watts;

    public PoweredPart(String name, double price, String brand, int watts) {
        super(name, price, brand);             // super() must be the first statement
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
    // getType() and getScore() are still abstract: the first concrete class must implement them
}

// ============ Peripheral ============
/** MODULE: Abstract class with non-abstract members (quality field + getter). */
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

// ============ CPU ============
class CPU extends PoweredPart {

    private String socket;
    private int cores;

    public CPU(String name, double price, String brand, String socket, int cores, int watts) {
        super(name, price, brand, watts);
        this.socket = socket;
        this.cores = cores;
    }

    public String getSocket() { return socket; }
    public int getCores()     { return cores; }

    @Override
    public String getType() { return "CPU"; }

    @Override
    public int getScore() { return Rateable.clamp(cores * 12); }

    @Override
    protected String extraInfo() {
        return " " + cores + "-core " + socket + super.extraInfo();
    }

    /** MODULE: Overriding rules - same signature, same exception, same access. */
    @Override
    public void checkCompatibility(Part other) throws IncompatibleException {
        if (other instanceof Motherboard) {
            Motherboard board = (Motherboard) other;     // downcasting
            if (!socket.equals(board.getSocket())) {
                throw new IncompatibleException("CPU socket " + socket
                        + " does not fit motherboard socket " + board.getSocket() + ".");
            }
        }
    }
}

// ============ Motherboard ============
class Motherboard extends Part {

    private String socket;
    private String ramType;
    private String formFactor;     // "ATX" or "mATX"

    public Motherboard(String name, double price, String brand,
                       String socket, String ramType, String formFactor) {
        super(name, price, brand);
        this.socket = socket;
        this.ramType = ramType;
        this.formFactor = formFactor;
    }

    public String getSocket()     { return socket; }
    public String getRamType()    { return ramType; }
    public String getFormFactor() { return formFactor; }

    @Override
    public String getType() { return "Motherboard"; }

    @Override
    public int getScore() { return formFactor.equals("ATX") ? 80 : 60; }

    @Override
    protected String extraInfo() {
        return " " + socket + " " + ramType + " " + formFactor;
    }

    @Override
    public void checkCompatibility(Part other) throws IncompatibleException {
        if (other instanceof CPU) {
            CPU cpu = (CPU) other;
            if (!socket.equals(cpu.getSocket())) {
                throw new IncompatibleException("Motherboard socket " + socket
                        + " does not fit CPU socket " + cpu.getSocket() + ".");
            }
        } else if (other instanceof RAM) {
            RAM ram = (RAM) other;
            if (!ramType.equals(ram.getRamType())) {
                throw new IncompatibleException("Motherboard needs " + ramType
                        + " but the RAM is " + ram.getRamType() + ".");
            }
        } else if (other instanceof PCCase) {
            PCCase pcCase = (PCCase) other;
            if (!pcCase.canFit(formFactor)) {
                throw new IncompatibleException("A " + formFactor
                        + " motherboard does not fit in this case.");
            }
        }
    }
}

// ============ RAM ============
class RAM extends Part {

    private String ramType;     // DDR4 or DDR5
    private int sizeGb;

    public RAM(String name, double price, String brand, String ramType, int sizeGb) {
        super(name, price, brand);
        this.ramType = ramType;
        this.sizeGb = sizeGb;
    }

    public String getRamType() { return ramType; }
    public int getSizeGb()     { return sizeGb; }

    @Override
    public String getType() { return "RAM"; }

    @Override
    public int getScore() {
        return Rateable.clamp(sizeGb * 2 + (ramType.equals("DDR5") ? 20 : 10));
    }

    @Override
    protected String extraInfo() { return " " + sizeGb + "GB " + ramType; }

    @Override
    public void checkCompatibility(Part other) throws IncompatibleException {
        if (other instanceof Motherboard) {
            Motherboard board = (Motherboard) other;
            if (!ramType.equals(board.getRamType())) {
                throw new IncompatibleException("This " + ramType
                        + " RAM does not work with a " + board.getRamType() + " motherboard.");
            }
        }
    }
}

// ============ GPU ============
class GPU extends PoweredPart {

    private int vramGb;

    public GPU(String name, double price, String brand, int vramGb, int watts) {
        super(name, price, brand, watts);
        this.vramGb = vramGb;
    }

    public int getVramGb() { return vramGb; }

    @Override
    public String getType() { return "GPU"; }

    @Override
    public int getScore() { return Rateable.clamp(vramGb * 8 + getWatts() / 5); }

    /** MODULE: Method overriding using super.describe() to reuse the parent's version. */
    @Override
    public String describe() {
        return super.describe() + " | " + vramGb + "GB VRAM";
    }
}

// ============ Storage ============
class Storage extends Part {

    private int sizeGb;
    private boolean nvme;

    public Storage(String name, double price, String brand, int sizeGb, boolean nvme) {
        super(name, price, brand);
        this.sizeGb = sizeGb;
        this.nvme = nvme;
    }

    public int getSizeGb() { return sizeGb; }
    public boolean isNvme() { return nvme; }

    @Override
    public String getType() { return "Storage"; }

    @Override
    public int getScore() { return Rateable.clamp(sizeGb / 20 + (nvme ? 10 : 0)); }

    @Override
    protected String extraInfo() { return " " + sizeGb + "GB " + (nvme ? "NVMe" : "SATA SSD"); }
}

// ============ PSU ============
/** MODULE: final class - cannot be extended. */
final class PSU extends Part {

    private int wattage;

    public PSU(String name, double price, String brand, int wattage) {
        super(name, price, brand);
        this.wattage = wattage;
    }

    public int getWattage() { return wattage; }

    public boolean canSupply(int neededWatts) {
        return wattage >= neededWatts;
    }

    @Override
    public String getType() { return "PSU"; }

    @Override
    public int getScore() { return Rateable.clamp(wattage / 10); }

    @Override
    protected String extraInfo() { return " " + wattage + "W"; }
}

// ============ PCCase ============
class PCCase extends Part {

    private String maxForm;     // biggest board it fits: "ATX" or "mATX"
    private int airflow;        // 1 to 10

    public PCCase(String name, double price, String brand, String maxForm, int airflow) {
        super(name, price, brand);
        this.maxForm = maxForm;
        this.airflow = airflow;
    }

    public boolean canFit(String boardForm) {
        if (boardForm.equals("ATX")) {
            return maxForm.equals("ATX");
        }
        return true;            // an mATX board fits in any case
    }

    @Override
    public String getType() { return "Case"; }

    @Override
    public int getScore() { return Rateable.clamp(airflow * 10); }

    @Override
    protected String extraInfo() { return " up to " + maxForm; }

    @Override
    public void checkCompatibility(Part other) throws IncompatibleException {
        if (other instanceof Motherboard) {
            Motherboard board = (Motherboard) other;
            if (!canFit(board.getFormFactor())) {
                throw new IncompatibleException("This case only fits " + maxForm
                        + " but your motherboard is " + board.getFormFactor() + ".");
            }
        }
    }
}

// ============ Monitor ============
class Monitor extends Peripheral {

    private int sizeInch;
    private int refreshHz;

    public Monitor(String name, double price, String brand, int quality, int sizeInch, int refreshHz) {
        super(name, price, brand, quality);
        this.sizeInch = sizeInch;
        this.refreshHz = refreshHz;
    }

    @Override
    public String getType() { return "Monitor"; }

    @Override
    public int getScore() { return Rateable.clamp(refreshHz / 2 + getQuality() * 3); }

    @Override
    protected String extraInfo() { return " " + sizeInch + "in " + refreshHz + "Hz"; }
}

// ============ Mouse ============
class Mouse extends Peripheral {

    private int dpi;

    public Mouse(String name, double price, String brand, int quality, int dpi) {
        super(name, price, brand, quality);
        this.dpi = dpi;
    }

    @Override
    public String getType() { return "Mouse"; }

    @Override
    public int getScore() { return Rateable.clamp(getQuality() * 10); }

    @Override
    protected String extraInfo() { return " " + dpi + " DPI"; }
}

// ============ Keyboard ============
class Keyboard extends Peripheral {

    private boolean mechanical;

    public Keyboard(String name, double price, String brand, int quality, boolean mechanical) {
        super(name, price, brand, quality);
        this.mechanical = mechanical;
    }

    public boolean isMechanical() { return mechanical; }

    @Override
    public String getType() { return "Keyboard"; }

    @Override
    public int getScore() { return Rateable.clamp(getQuality() * 10 + (mechanical ? 5 : 0)); }

    @Override
    protected String extraInfo() { return mechanical ? " Mechanical" : " Membrane"; }
}

// ============ Player ============
/** MODULES: Encapsulation (private fields, getters/setters), Constructor overloading + chaining. */
class Player {

    private String name;
    private double budget;

    public Player() {
        this("Guest");                         // calls the 1-parameter constructor
    }

    public Player(String name) {
        this(name, 50000);                     // calls the 2-parameter constructor
    }

    public Player(String name, double budget) {
        this.name = name;
        this.budget = budget;
    }

    public String getName()   { return name; }
    public double getBudget() { return budget; }

    public void setName(String name) { this.name = name; }

    public void setBudget(double budget) {
        if (budget > 0) {
            this.budget = budget;
        }
    }
}

// ============ BuildScore ============
/** MODULE: Immutable class - final fields, no setters, values set only by the constructor. */
final class BuildScore {

    private final int partScore;
    private final int bonus;

    public BuildScore(int partScore, int bonus) {
        this.partScore = partScore;
        this.bonus = bonus;
    }

    public int getPartScore() { return partScore; }
    public int getBonus()     { return bonus; }

    public int getTotal() {
        return Math.min(Rateable.MAX_SCORE, partScore + bonus);
    }

    public String getRank() {
        int total = getTotal();
        if (total >= 85) return "S - Ultimate Rig";
        if (total >= 70) return "A - Great Build";
        if (total >= 55) return "B - Solid Build";
        return "C - Entry Level";
    }
}

// ============ Build ============
/** MODULES: Polymorphism, Autoboxing, Methods with throws lists, Static constants. */
class Build {

    public static final int TOTAL_SLOTS = 10;
    public static final String[] TYPE_NAMES = {
        "CPU", "Motherboard", "RAM", "GPU", "Storage",
        "PSU", "Case", "Monitor", "Mouse", "Keyboard"
    };

    private Part[] slots = new Part[TOTAL_SLOTS];            // Part[] can hold any child class
    private double budget;
    private ArrayList<Double> totalHistory = new ArrayList<>();

    public Build(double budget) {
        this.budget = budget;
    }

    /** Flowchart: "Compatible?" -> "Total price within budget?" -> "Add part to the build". */
    public void addPart(int slot, Part newPart) throws IncompatibleException, BudgetException {
        // 1. Compatibility. checkCompatibility() is chosen at runtime (dynamic polymorphism).
        for (int i = 0; i < slots.length; i++) {
            if (i != slot && slots[i] != null) {
                newPart.checkCompatibility(slots[i]);
            }
        }
        checkPower(slot, newPart);

        // 2. Budget
        double oldPrice = (slots[slot] == null) ? 0 : slots[slot].getPrice();
        double newTotal = getTotalPrice() - oldPrice + newPart.getPrice();
        if (newTotal > budget) {
            throw new BudgetException(newTotal - budget);
        }

        // 3. Add
        slots[slot] = newPart;
        totalHistory.add(newTotal);            // autoboxing: double -> Double
    }

    private void checkPower(int slot, Part newPart) throws IncompatibleException {
        int watts = Powered.BASE_WATTS;
        PSU psu = null;
        for (int i = 0; i < slots.length; i++) {
            Part current = (i == slot) ? newPart : slots[i];
            if (current instanceof Powered) {
                watts += ((Powered) current).getWatts();   // cast to an interface type
            }
            if (current instanceof PSU) {
                psu = (PSU) current;
            }
        }
        if (psu != null && !psu.canSupply(watts)) {
            throw new IncompatibleException("PSU too weak: build needs about " + watts
                    + "W but the PSU gives " + psu.getWattage() + "W.");
        }
    }

    public Part getPart(int slot) { return slots[slot]; }
    public double getBudget()     { return budget; }

    public double getTotalPrice() {
        double total = 0;
        for (Part p : slots) {
            if (p != null) total += p.getPrice();
        }
        return total;
    }

    public double getRemaining() {
        return budget - getTotalPrice();
    }

    public int getTotalWatts() {
        int watts = Powered.BASE_WATTS;
        for (Part p : slots) {
            if (p instanceof Powered) {
                watts += ((Powered) p).getWatts();
            }
        }
        return watts;
    }

    public int getChosenCount() {
        int count = 0;
        for (Part p : slots) {
            if (p != null) count++;
        }
        return count;
    }

    public boolean isComplete() {
        return getChosenCount() == TOTAL_SLOTS;
    }

    public ArrayList<String> getMissingTypes() {
        ArrayList<String> missing = new ArrayList<>();
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) missing.add(TYPE_NAMES[i]);
        }
        return missing;
    }

    public double getLastTotal() {
        if (totalHistory.isEmpty()) return 0;
        return totalHistory.get(totalHistory.size() - 1);  // auto-unboxing: Double -> double
    }

    public BuildScore calculateScore() {
        int sum = 0;
        for (Part p : slots) {
            if (p != null) sum += p.getScore();            // polymorphism
        }
        int average = sum / TOTAL_SLOTS;
        int bonus = (int) Math.min(10, (getRemaining() / budget) * 20);
        return new BuildScore(average, bonus);
    }
}

// ============ Catalog ============
/** MODULE: Static methods - the shop needs no object. Returns Part[] (polymorphism). */
final class Catalog {

    private Catalog() {
    }

    public static Part[] getOptions(int type) {
        switch (type) {
            case 0:
                return new Part[] {
                    new CPU("Core i3-12100F", 4500, "Intel", "LGA1700", 4, 58),
                    new CPU("Ryzen 5 5500", 4800, "AMD", "AM4", 6, 65),
                    new CPU("Ryzen 5 5600", 5500, "AMD", "AM4", 6, 65),
                    new CPU("Core i5-12400F", 7500, "Intel", "LGA1700", 6, 65),
                    new CPU("Ryzen 7 5700X", 9500, "AMD", "AM4", 8, 65),
                    new CPU("Core i5-13400F", 10500, "Intel", "LGA1700", 10, 65),
                    new CPU("Ryzen 5 7600", 11500, "AMD", "AM5", 6, 65),
                    new CPU("Ryzen 7 7700", 16500, "AMD", "AM5", 8, 65),
                    new CPU("Ryzen 7 7800X3D", 24500, "AMD", "AM5", 8, 120)
                };
            case 1:
                return new Part[] {
                    new Motherboard("A520M-HDV", 3500, "ASRock", "AM4", "DDR4", "mATX"),
                    new Motherboard("H610M-K D4", 4300, "ASUS", "LGA1700", "DDR4", "mATX"),
                    new Motherboard("B450M Pro", 4500, "MSI", "AM4", "DDR4", "mATX"),
                    new Motherboard("B550M DS3H", 5800, "Gigabyte", "AM4", "DDR4", "mATX"),
                    new Motherboard("A620M-HDV", 5800, "ASRock", "AM5", "DDR5", "mATX"),
                    new Motherboard("B660M DS3H", 6500, "Gigabyte", "LGA1700", "DDR4", "mATX"),
                    new Motherboard("B550 Gaming Plus", 7500, "MSI", "AM4", "DDR4", "ATX"),
                    new Motherboard("B760 Gaming Plus", 8500, "MSI", "LGA1700", "DDR4", "ATX"),
                    new Motherboard("B650M DS3H", 8500, "Gigabyte", "AM5", "DDR5", "mATX"),
                    new Motherboard("B650 Tomahawk", 11500, "MSI", "AM5", "DDR5", "ATX")
                };
            case 2:
                return new Part[] {
                    new RAM("Fury 8GB 3200", 1200, "Kingston", "DDR4", 8),
                    new RAM("Fury 16GB 3200", 2500, "Kingston", "DDR4", 16),
                    new RAM("Vengeance 32GB 3200", 4800, "Corsair", "DDR4", 32),
                    new RAM("Fury Beast 16GB 5200", 3800, "Kingston", "DDR5", 16),
                    new RAM("Vengeance 16GB 5600", 4500, "Corsair", "DDR5", 16),
                    new RAM("Fury Beast 32GB 5600", 6500, "Kingston", "DDR5", 32),
                    new RAM("Trident Z5 32GB 6000", 8500, "G.Skill", "DDR5", 32),
                    new RAM("Trident Z5 64GB 6000", 16000, "G.Skill", "DDR5", 64)
                };
            case 3:
                return new Part[] {
                    new GPU("GT 1030 2GB", 3800, "Nvidia", 2, 30),
                    new GPU("GTX 1650 4GB", 6500, "Nvidia", 4, 75),
                    new GPU("RX 6500 XT 4GB", 7000, "AMD", 4, 107),
                    new GPU("RTX 3050 6GB", 12000, "Nvidia", 6, 70),
                    new GPU("RX 6600", 14500, "AMD", 8, 132),
                    new GPU("RTX 4060", 19000, "Nvidia", 8, 115),
                    new GPU("RTX 5060", 22000, "Nvidia", 8, 145),
                    new GPU("RTX 5060 Ti 16GB", 29500, "Nvidia", 16, 180),
                    new GPU("RTX 5070", 38000, "Nvidia", 12, 250)
                };
            case 4:
                return new Part[] {
                    new Storage("A400 240GB", 900, "Kingston", 240, false),
                    new Storage("BX500 500GB", 1800, "Crucial", 500, false),
                    new Storage("NV2 500GB", 2000, "Kingston", 500, true),
                    new Storage("NV2 1TB", 3500, "Kingston", 1000, true),
                    new Storage("SN770 2TB", 7500, "WD", 2000, true),
                    new Storage("SN850X 2TB", 10500, "WD", 2000, true)
                };
            case 5:
                return new Part[] {
                    new PSU("Basic 200W", 1200, "Thermaltake", 200),
                    new PSU("CV450", 2200, "Corsair", 450),
                    new PSU("CX550", 3000, "Corsair", 550),
                    new PSU("CX650", 3800, "Corsair", 650),
                    new PSU("RM750e Gold", 7000, "Corsair", 750),
                    new PSU("Focus 850W Gold", 7500, "Seasonic", 850),
                    new PSU("RM1000e Gold", 9500, "Corsair", 1000)
                };
            case 6:
                return new Part[] {
                    new PCCase("Nano Mini", 1800, "Tecware", "mATX", 4),
                    new PCCase("Forge M2", 2500, "Tecware", "mATX", 6),
                    new PCCase("H5 Flow", 4800, "NZXT", "ATX", 7),
                    new PCCase("4000D Airflow", 5500, "Corsair", "ATX", 8),
                    new PCCase("Lancool 216", 6500, "Lian Li", "ATX", 9),
                    new PCCase("O11 Dynamic", 8500, "Lian Li", "ATX", 8)
                };
            case 7:
                return new Part[] {
                    new Monitor("22in Basic 60Hz", 3200, "AOC", 3, 22, 60),
                    new Monitor("24in Office", 4500, "AOC", 4, 24, 75),
                    new Monitor("24in IPS 100Hz", 5200, "Xiaomi", 5, 24, 100),
                    new Monitor("24in Gaming 144Hz", 6500, "Gigabyte", 6, 24, 144),
                    new Monitor("27in Gaming", 9500, "Gigabyte", 7, 27, 144),
                    new Monitor("27in QHD 165Hz", 12500, "MSI", 8, 27, 165),
                    new Monitor("27in 4K Pro", 19000, "LG", 9, 27, 144),
                    new Monitor("27in 240Hz", 17000, "ASUS", 9, 27, 240)
                };
            case 8:
                return new Part[] {
                    new Mouse("Basic Optical", 300, "Logitech", 3, 1000),
                    new Mouse("M602 Griffin", 800, "Redragon", 5, 7200),
                    new Mouse("G102", 1000, "Logitech", 6, 8000),
                    new Mouse("G304 Wireless", 2300, "Logitech", 7, 12000),
                    new Mouse("Viper V3", 3500, "Razer", 9, 30000),
                    new Mouse("Superlight 2", 8500, "Logitech", 10, 44000)
                };
            default:
                return new Part[] {
                    new Keyboard("K120", 450, "Logitech", 3, false),
                    new Keyboard("Kumara", 1800, "Redragon", 6, true),
                    new Keyboard("RK61", 2800, "Royal Kludge", 7, true),
                    new Keyboard("K2 Wireless", 4200, "Keychron", 8, true),
                    new Keyboard("K8 Pro", 5500, "Keychron", 9, true),
                    new Keyboard("60HE", 10500, "Wooting", 10, true)
                };
        }
    }
}

// ============ GameUtil ============
/** MODULES: Static methods, Method overloading, Pass-by-value. */
final class GameUtil {

    private GameUtil() {                       // utility class: nobody creates an object
    }

    // ---- overloaded methods (same name, different parameter types) ----
    public static String repeat(char c, int times) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < times; i++) sb.append(c);
        return sb.toString();
    }

    private static final int WIDTH = 55;

    public static void line() {
        System.out.println(repeat('=', WIDTH));
    }

    public static void line(String title) {
    line();
    int spaces = (WIDTH - title.length()) / 2;
    System.out.println(repeat(' ', spaces) + title);
    line();
}
    public static String formatMoney(double amount) {
        return "PHP " + String.format("%,.0f", amount);
    }

    public static String formatMoney(int amount) {
        return "PHP " + String.format("%,d", amount);
    }

    // ---- pass-by-value: the caller's variable is NOT changed ----
    public static double applyDiscount(double price) {
        price = price * 0.90;                  // changes only the local copy
        return price;
    }

    // ---- input helpers ----
    public static int readInt(Scanner in, String prompt) {
        return readInt(in, prompt, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public static int readInt(Scanner in, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String text = in.nextLine().trim();
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // fall through to the message below
            }
            System.out.println("  Please enter a number from " + min + " to " + max + ".");
        }
    }

    public static double readDouble(Scanner in, String prompt, double min) {
        while (true) {
            System.out.print(prompt);
            String text = in.nextLine().trim();
            try {
                double value = Double.parseDouble(text);
                if (value >= min) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // fall through to the message below
            }
            System.out.println("  Please enter a number of at least " + min + ".");
        }
    }
}

// ============ ConceptDemo ============
/**
 * Hidden menu option 5. Runs one labeled example of every module topic that
 * the normal game flow does not show on screen.
 */
final class ConceptDemo {

    private ConceptDemo() {
    }

    // MODULE: Method Overloading + Autoboxing
    private static void draw(Integer i) { System.out.println("    draw(Integer) called (10 was autoboxed)"); }
    private static void show(Integer i) { System.out.println("    show(Integer) called"); }
    private static void show(int i)     { System.out.println("    show(int) called (no autoboxing needed)"); }

    public static void run() {
        GameUtil.line("CONCEPT DEMO");

        System.out.println("1. Method overloading + autoboxing");
        System.out.println("    " + GameUtil.formatMoney(1500.5) + " (double)  "
                + GameUtil.formatMoney(1500) + " (int)");
        draw(10);
        show(10);

        System.out.println("2. Pass-by-value");
        double price = 1000;
        double sale = GameUtil.applyDiscount(price);
        System.out.println("    original = " + price + ", returned = " + sale
                + " (original did not change)");

        System.out.println("3. Static vs instance + autoboxing/unboxing in Build");
        Build demoBuild = new Build(50000);
        try {
            demoBuild.addPart(0, Catalog.getOptions(0)[0]);
            System.out.println("    last total (unboxed Double -> double) = "
                    + GameUtil.formatMoney(demoBuild.getLastTotal()));
        } catch (IncompatibleException | BudgetException e) {
            System.out.println("    " + e.getMessage());
        }
        System.out.println("    Part.getPartCount() [static, shared]  = " + Part.getPartCount());
        System.out.println("    Catalog.getOptions(0)[0].getName() [instance] = "
                + Catalog.getOptions(0)[0].getName());

        System.out.println("4. Constructor overloading + chaining");
        Player guest = new Player();
        Player named = new Player("Riven");
        Player full = new Player("Nika", 80000);
        System.out.println("    " + guest.getName() + " / " + named.getName()
                + " / " + full.getName() + " " + full.getBudget());

        System.out.println("5. Encapsulation + immutable class");
        BuildScore fixed = new BuildScore(80, 5);       // no setters exist
        System.out.println("    BuildScore total = " + fixed.getTotal() + ", rank " + fixed.getRank());

        System.out.println("6. Inheritance, Object class, final method, super");
        Part gpu = Catalog.getOptions(3)[1];
        System.out.println("    " + gpu.describe());    // GPU.describe() calls super.describe()
        System.out.println("    brand (final method) = " + gpu.getBrand());
        System.out.println("    label (package-private) = " + gpu.label());
        Object asObject = gpu;                          // every class inherits from Object
        System.out.println("    equals(self) = " + asObject.equals(gpu));

        System.out.println("7. Abstract class + interfaces");
        Rateable rated = gpu;
        System.out.println("    stars " + rated.stars() + " score " + rated.getScore()
                + "/" + Rateable.MAX_SCORE);
        System.out.println("    10% off price = " + GameUtil.formatMoney(gpu.getPrice(0.10)));
        System.out.println("    isHighPower(132W) = " + Powered.isHighPower(132));

        System.out.println("8. Polymorphism: same call, different behavior (overriding)");
        Part[] mixed = { Catalog.getOptions(0)[0], Catalog.getOptions(8)[4], Catalog.getOptions(5)[1] };
        for (Part p : mixed) {
            System.out.println("    " + p.getType() + " score = " + p.getScore());
        }

        System.out.println("9. Upcasting, downcasting, ClassCastException");
        Part upcast = gpu;                              // upcasting (automatic)
        GPU downcast = (GPU) upcast;                    // downcasting (explicit, safe)
        System.out.println("    downcast VRAM = " + downcast.getVramGb() + "GB");
        try {
            CPU wrong = (CPU) upcast;                   // compiles, fails at runtime
            System.out.println(wrong);
        } catch (ClassCastException e) {
            System.out.println("    ClassCastException caught: a GPU is not a CPU");
        }
        System.out.println();
    }
}