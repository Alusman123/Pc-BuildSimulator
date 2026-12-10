import java.util.ArrayList;
import java.util.Scanner;

public class App {

    private Scanner input = new Scanner(System.in);
    private Player player;
    private Build build;

    public static void main(String[] args) {
        App game = new App();
        game.start();
    }

    public void start() {
        GameUtil.line("PC BUILD SIMULATOR", GameUtil.GOLD);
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
                    running = !finishBuild();
                    break;            
                case 4:
                    GameUtil.clearScreen();
                    GameUtil.line("GAME OVER! ULIT KA NALANG BOSS", GameUtil.RED);
                    System.out.println("  THANKYOU BOSSING BALIK KA!, " + player.getName() + "!");
                    GameUtil.line();
                    running = false;
                    break;
                default:
                    ConceptDemo.run();
                    break;
            }
        }
    }
    
private void setupPlayer() {
    System.out.print("Enter your name (press Enter if Guest) : ");
    String name = input.nextLine().trim();
    System.out.println("-->");

    final double MIN_BUDGET = 20000;
    final double MAX_BUDGET = 100000;
    double budget = 0;
    boolean valid = false;

    while (!valid) {
        System.out.print("Set your budget -- " + GameUtil.formatMoney(MIN_BUDGET) + " min :  ");
        String text = input.nextLine().trim().toLowerCase().replace(",", "");
        System.out.println("--");

        try {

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
            System.out.println("Invalid input! Please type numbers only 20000 or 20k");
        }
    }

    player = name.isEmpty() ? new Player() : new Player(name);
    player.setBudget(budget);
    build = new Build(player.getBudget());
    System.out.println("Welcome Bossing!, " + player.getName() + "! Budget: "
            + GameUtil.GREEN + GameUtil.formatMoney(player.getBudget()) + GameUtil.RESET);
}

    private void showMainMenu() {
        GameUtil.line("BUILD MENU  |  Installed: " + build.getChosenCount() + "/" + Build.TOTAL_SLOTS
                + "  |  Budget Left: " + GameUtil.formatMoney(build.getRemaining()));
        System.out.println("  1. Add a part");
        System.out.println("  2. Show my build");
        System.out.println("  3. Done Building");
        System.out.println("  4. Quit");
        System.out.println("  5. Concept Demo");
    }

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

        while (slot < Build.TOTAL_SLOTS) {
            boolean added = chooseForSlot(slot);
            if (!added) {
                return;
            }
            slot = nextEmptySlot(slot);
        }
        showAddedParts();
        System.out.println("\n  All " + Build.TOTAL_SLOTS + " parts are chosen! Pick 3. Done Building to see your score.");
    }


    private void showAddedParts() {
        GameUtil.clearScreen();
        for (int i = 0; i < Build.TOTAL_SLOTS; i++) {
            Part done = build.getPart(i);
            if (done != null) {
                System.out.println("  " + GameUtil.GREEN + "PART ADDED: " + done.describe() + GameUtil.RESET);
            }
        }
    }

    private boolean chooseForSlot(int slot) {
        Part[] options = Catalog.getOptions(slot);
        showAddedParts();
        while (true) {
            System.out.println();
            System.out.println("  Choose your " + Build.TYPE_NAMES[slot].toUpperCase()
                    + "   (Budget left: " + GameUtil.GREEN + GameUtil.formatMoney(build.getRemaining()) + GameUtil.RESET + ")");
            printShopTable(options);
            System.out.println();
            int pick = GameUtil.readInt(input, "Choose a part (0 = back to menu): ", 0, options.length);
            if (pick == 0) {
                return false;
            }
            Part chosen = options[pick - 1];

            try {
                build.addPart(slot, chosen);
                System.out.println("\n" + GameUtil.GREEN + "PART ADDED: " + chosen.describe() + GameUtil.RESET);
                return true;
            } catch (IncompatibleException e) {
                System.out.println("\n" + GameUtil.RED + "NOT COMPATIBLE: " + e.getMessage() + " Please choose another part." + GameUtil.RESET);
            } catch (BudgetException e) {
                System.out.println("\n" + GameUtil.RED + "NOT ENOUGH BUDGET: " + GameUtil.formatMoney(e.getShortBy())
                        + ". Part not added." + GameUtil.RESET);
                return false;
            }
        }
    }

    private String truncate(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) {
            return text;
        }
        return text.substring(0, maxLen - 3) + "...";
    }

    private void printShopTable(Part[] options) {
        String[] titles = columnTitles(options[0]);
        int cols = titles.length + 4;
        String[][] rows = new String[options.length + 1][cols];

        rows[0][0] = "No.";
        rows[0][1] = "Brand";
        rows[0][2] = "Name";
        for (int c = 0; c < titles.length; c++) {
            rows[0][3 + c] = titles[c];
        }
        rows[0][cols - 1] = "Price";

        for (int i = 0; i < options.length; i++) {
            Part p = options[i];
            String[] values = columnValues(p);
            rows[i + 1][0] = (i + 1) + ".";
            rows[i + 1][1] = p.getBrand();
            rows[i + 1][2] = truncate(p.getName(), 24);
            for (int c = 0; c < values.length; c++) {
                rows[i + 1][3 + c] = values[c];
            }
            rows[i + 1][cols - 1] = GameUtil.formatMoney(p.getPrice());
        }

        int[] widths = new int[cols];
        int total = 2 * (cols - 1);
        for (int c = 0; c < cols; c++) {
            for (String[] row : rows) {
                widths[c] = Math.max(widths[c], row[c].length());
            }
            total += widths[c];
        }

        printRow(rows[0], widths);
        System.out.println("  " + GameUtil.repeat('-', total));
        for (int i = 1; i < rows.length; i++) {
            printRow(rows[i], widths);
        }
    }

    private void printRow(String[] row, int[] widths) {
        StringBuilder sb = new StringBuilder("  ");
        int last = row.length - 1;
        for (int c = 0; c < row.length; c++) {
            String format = "%-" + widths[c] + "s";
            sb.append(String.format(format, row[c]));
            if (c < last) {
                sb.append("  ");
            }
        }
        System.out.println(sb);
    }

    private String yesNo(boolean value) {
        return value ? "Yes" : "No";
    }

    private String[] columnTitles(Part p) {
        if (p instanceof CPU)        return new String[] {"Cores", "Threads", "Socket", "Watts"};
        if (p instanceof Motherboard) return new String[] {"Socket", "RAM Type", "Form Factor"};
        if (p instanceof RAM)        return new String[] {"Size", "RAM Type", "Speed", "RGB", "Quality"};
        if (p instanceof GPU)        return new String[] {"VRAM", "Watts"};
        if (p instanceof Storage)    return new String[] {"Size", "NVMe", "Quality"};
        if (p instanceof CPUCooler)  return new String[] {"Sockets", "Cooling", "Airflow", "RGB"};
        if (p instanceof PSU)        return new String[] {"Wattage", "Quality"};
        if (p instanceof PCCase)     return new String[] {"Case Size", "Max Board", "Airflow", "RGB"};
        if (p instanceof Monitor)    return new String[] {"Size", "Max Res", "Refresh", "Quality"};
        if (p instanceof Mouse)      return new String[] {"DPI", "Quality", "RGB"};
        return new String[] {"Mechanical", "Quality", "RGB"};
    }

    private String[] columnValues(Part p) {
        if (p instanceof CPU) {
            CPU x = (CPU) p;
            return new String[] {String.valueOf(x.getCores()), String.valueOf(x.getThreads()),
                    x.getSocket(), x.getWatts() + "W"};
        }
        if (p instanceof Motherboard) {
            Motherboard x = (Motherboard) p;
            return new String[] {x.getSocket(), x.getRamType(), x.getFormFactor()};
        }
        if (p instanceof RAM) {
            RAM x = (RAM) p;
            return new String[] {x.getSizeGb() + "GB", x.getRamType(), x.getSpeedMhz() + "MHz",
                    yesNo(x.isRgb()), x.getQuality() + "/10"};
        }
        if (p instanceof GPU) {
            GPU x = (GPU) p;
            return new String[] {x.getVramGb() + "GB", x.getWatts() + "W"};
        }
        if (p instanceof Storage) {
            Storage x = (Storage) p;
            return new String[] {x.getSizeGb() + "GB", yesNo(x.isNvme()), x.getQuality() + "/10"};
        }
        if (p instanceof CPUCooler) {
            CPUCooler x = (CPUCooler) p;
            return new String[] {x.getSockets(), x.getWatts() + "W", x.getAirflow() + "/10", yesNo(x.isRgb())};
        }
        if (p instanceof PSU) {
            PSU x = (PSU) p;
            return new String[] {x.getWattage() + "W", x.getQuality() + "/10"};
        }
        if (p instanceof PCCase) {
            PCCase x = (PCCase) p;
            return new String[] {x.getFormFactor(), x.getMaxForm(), x.getAirflow() + "/10", yesNo(x.isRgb())};
        }
        if (p instanceof Monitor) {
            Monitor x = (Monitor) p;
            return new String[] {x.getSizeInch() + "in", x.getMaxResolution(), x.getRefreshHz() + "Hz", x.getQuality() + "/10"};
        }
        if (p instanceof Mouse) {
            Mouse x = (Mouse) p;
            return new String[] {String.valueOf(x.getDpi()), x.getQuality() + "/10", yesNo(x.isRgb())};
        }
        Keyboard x = (Keyboard) p;
        return new String[] {yesNo(x.isMechanical()), x.getQuality() + "/10", yesNo(x.isRgb())};
    }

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
        return Build.TOTAL_SLOTS;
    }

    private void showBuild() {
        GameUtil.line("YOUR BUILD");          
        printParts();
        System.out.println("  Build Cost : " + GameUtil.YELLOW + GameUtil.formatMoney(build.getTotalPrice()) + GameUtil.RESET);
        System.out.println("  Budget left : " + GameUtil.formatMoney(build.getRemaining()));
        System.out.println("  Watts Used   : " + build.getTotalWatts() + "W");
    }

    private String detailOf(Part p) {
        return p.describe().substring(p.getType().length() + 2);   // remove "CPU: " at the front
    }

    private void printParts() {
        int detailWidth = 7;
        for (int i = 0; i < Build.TOTAL_SLOTS; i++) {
            Part p = build.getPart(i);
            if (p != null) {
                detailWidth = Math.max(detailWidth, detailOf(p).length());
            }
        }

        System.out.printf("  %-7s %-11s %-" + detailWidth + "s  %11s%n", "Rating", "Part", "Details", "Price");
        System.out.println("  " + GameUtil.repeat('-', 7 + 1 + 11 + 1 + detailWidth + 2 + 11));

        for (int i = 0; i < Build.TOTAL_SLOTS; i++) {
            Part p = build.getPart(i);
            if (p == null) {
                System.out.printf("  %-7s %-11s %s%n", "", Build.TYPE_NAMES[i], "(not chosen)");
            } else {
                System.out.printf("  %s%-7s %-11s %-" + detailWidth + "s  %11s%s%n",
                        GameUtil.LIGHT_BLUE, p.stars(), p.getType(), detailOf(p),
                        GameUtil.formatMoney(p.getPrice()), GameUtil.RESET);
            }
        }
    }

    private boolean finishBuild() { 
        if (!build.isComplete()) {
            ArrayList<String> missing = build.getMissingTypes();
            System.out.println("Your build is not complete. Missing parts: " + missing);
            return false;
        }
        GameUtil.line("FINAL BUILD - " + player.getName());
        printParts();
        BuildScore score = build.calculateScore();
        System.out.println();
        System.out.println("  Build Cost : " + GameUtil.YELLOW + GameUtil.formatMoney(build.getTotalPrice()) + GameUtil.RESET);
        System.out.println("  Watts Used   : " + build.getTotalWatts() + "W");
        System.out.println("  Performance  : " + score.getPartScore() + " / " + Rateable.MAX_SCORE);
        System.out.println("  Money Saved  : +" + score.getBonus());
        String ratingColor = score.getTotal() >= 70 ? GameUtil.ORANGE
                : (score.getTotal() >= 55 ? GameUtil.GREEN : GameUtil.PINK);
        System.out.println("  " + ratingColor + "Build Rating : " + score.getTotal()
                + "  Rate " + score.getRank() + GameUtil.RESET);
        System.out.println("  " + build.getBottleneckSummary());
        return true;
    }
}

final class ConceptDemo {

    private ConceptDemo() {
    }

    private static void draw(Integer i) { System.out.println("    draw(Integer) called (10 was autoboxed)"); }
    private static void show(Integer i) { System.out.println("    show(Integer) called"); }
    private static void show(int i)     { System.out.println("    show(int) called (no autoboxing needed)"); }

    public static void run() {
        GameUtil.line("CONCEPT DEMO", GameUtil.CYAN ); System.out.println();

        System.out.println("1. Method overloading + autoboxing");
        System.out.println("    " + GameUtil.formatMoney(1500.5) + " (double)  "
                + GameUtil.formatMoney(1500) + " (int)");
        draw(10);
        show(10);
        System.out.println();

        System.out.println("2. Pass-by-value");
        double price = 1000;
        double sale = GameUtil.applyDiscount(price);
        System.out.println("    original = " + price + ", returned = " + sale
                + " (original did not change)");
                 System.out.println();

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
                 System.out.println();

        System.out.println("4. Constructor overloading + chaining");
        Player guest = new Player();
        Player named = new Player("Riven");
        Player full = new Player("Nika", 80000);
        System.out.println("    " + guest.getName() + " / " + named.getName()
                + " / " + full.getName() + " " + full.getBudget());
                 System.out.println();

        System.out.println("5. Encapsulation + immutable class");
        BuildScore fixed = new BuildScore(80, 5);
        System.out.println("    BuildScore total = " + fixed.getTotal() + ", rank " + fixed.getRank());

        System.out.println("6. Inheritance, Object class, final method, super");
        Part gpu = Catalog.getOptions(3)[1];
        System.out.println("    " + gpu.describe());
        System.out.println("    brand (final method) = " + gpu.getBrand());
        System.out.println("    label (package-private) = " + gpu.label());
        Object asObject = gpu;
        System.out.println("    equals(self) = " + asObject.equals(gpu));
        System.out.println();

        System.out.println("7. Abstract class + interfaces");
        Rateable rated = gpu;
        System.out.println("    stars " + rated.stars() + " score " + rated.getScore()
                + "/" + Rateable.MAX_SCORE);
        System.out.println("    10% off price = " + GameUtil.formatMoney(gpu.getPrice(0.10)));
        System.out.println("    isHighPower(132W) = " + Powered.isHighPower(132));
        System.out.println();

        System.out.println("8. Polymorphism: same call, different behavior (overriding)");
        Part[] mixed = { Catalog.getOptions(0)[0], Catalog.getOptions(8)[4], Catalog.getOptions(5)[1] };
        for (Part p : mixed) {
            System.out.println("    " + p.getType() + " score = " + p.getScore());
            System.out.println();
        }

        System.out.println("9. Upcasting, downcasting, ClassCastException");
        Part upcast = gpu;
        GPU downcast = (GPU) upcast;
        System.out.println("    downcast VRAM = " + downcast.getVramGb() + "GB");
        try {
            CPU wrong = (CPU) upcast;
            System.out.println(wrong);
        } catch (ClassCastException e) {
            System.out.println("    ClassCastException caught: a GPU is not a CPU");
        }
        System.out.println();
    }
}