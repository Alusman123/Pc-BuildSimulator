import java.util.ArrayList;
import java.util.Scanner;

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
        if (total >= 85) return "S - Mamaw Build!!!";
        if (total >= 70) return "A - Palo yung build boss!!";
        if (total >= 55) return "B - Solid Build Boss";
        return "C - Palag nayan!";
    }
}


class Build {

    public static final int TOTAL_SLOTS = 11;
    public static final String[] TYPE_NAMES = {
        "CPU", "Motherboard", "RAM", "GPU", "Storage",
        "PSU", "Case", "Monitor", "Mouse", "Keyboard", "CPU Cooler"
    };

    private Part[] slots = new Part[TOTAL_SLOTS];            // Part[] can hold any child class
    private double budget;
    private ArrayList<Double> totalHistory = new ArrayList<>();

    public Build(double budget) {
        this.budget = budget;
    }

    public void addPart(int slot, Part newPart) throws IncompatibleException, BudgetException {
        for (int i = 0; i < slots.length; i++) {
            if (i != slot && slots[i] != null) {
                newPart.checkCompatibility(slots[i]);
            }
        }

        checkPower(slot, newPart);

        double oldPrice = (slots[slot] == null) ? 0 : slots[slot].getPrice();
        double newTotal = getTotalPrice() - oldPrice + newPart.getPrice();
        if (newTotal > budget) {
            throw new BudgetException(newTotal - budget);
        }

        slots[slot] = newPart;
        totalHistory.add(newTotal);            // autoboxing: double -> Double
    }

    public void removePart(int slot) {
        if (slot >= 0 && slot < slots.length && slots[slot] != null) {
            slots[slot] = null;
            totalHistory.add(getTotalPrice());
        }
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

    public String getBottleneckSummary() {
        Part cpuPart = slots[0];
        Part gpuPart = slots[3];
        Part monPart = slots[7];

        if (!(cpuPart instanceof CPU) || !(gpuPart instanceof GPU)) {
            return "Bottleneck   : N/A (Missing CPU or GPU)";
        }

        String res = "1080p";
        int hz = 60;
        if (monPart instanceof Monitor) {
            res = ((Monitor) monPart).getMaxResolution();
            hz = ((Monitor) monPart).getRefreshHz();
        }

        int cpuFps = Benchmark.cpuFps(cpuPart);              // what the CPU can feed
        int gpuFps = Benchmark.gpuFps((GPU) gpuPart, res);   // what the GPU can draw at this resolution
        int fps = Math.min(cpuFps, gpuFps);
        int high = Math.max(cpuFps, gpuFps);
        int gap = (int) Math.round((high - fps) * 100.0 / high);

        String verdict;
        if (fps >= hz) {
            verdict = "Your screen is the limit (PC is faster than " + hz + "Hz)";
        } else if (gap <= 10) {
            verdict = "Balanced (good match)";
        } else if (cpuFps < gpuFps) {
            verdict = (gap <= 25 ? "Small" : "Big") + " CPU bottleneck (GPU wastes " + gap + "%)";
        } else {
            verdict = (gap <= 35 ? "GPU-limited, normal for gaming" : "Big GPU bottleneck")
                    + " (CPU " + gap + "% unused)";
        }

        int shown = Math.min(fps, hz);
        int screenPct = (int) Math.round(shown * 100.0 / hz);

        boolean bottleneck = (fps < hz) && (gap > 10);
        String resultColor = bottleneck ? GameUtil.RED : GameUtil.GREEN;

        return "Bottleneck Check @ " + res + " " + hz + "Hz\n"
             + "  " + GameUtil.GREEN + String.format("CPU can give : %4d FPS  ", cpuFps)
             + GameUtil.YELLOW + Benchmark.bar(cpuFps, high) + GameUtil.RESET + "\n"
             + "  " + GameUtil.GREEN + String.format("GPU can give : %4d FPS  ", gpuFps)
             + GameUtil.YELLOW + Benchmark.bar(gpuFps, high) + GameUtil.RESET + "\n"
             + "  " + resultColor + "Result       : " + verdict + GameUtil.RESET + "\n"
             + "  " + GameUtil.CYAN + "Your PC gives: ~" + fps + " FPS (" + screenPct + "% of your " + hz + "Hz screen)"
             + GameUtil.RESET;
    }
}

final class Benchmark {

    private Benchmark() {
    }

    private static final double CPU_FPS_PER_POINT = 2.6;
    private static final double GPU_FPS_PER_POINT = 0.95;

    public static int cpuIndex(Part cpu) {
        switch (cpu.getName()) {
            case "Ryzen 9 9950X3D":  return 98;
            case "Ryzen 7 9850X3D":  return 105;
            case "Ryzen 7 9800X3D":  return 100;
            case "Ryzen 7 9700X":    return 76;
            case "Ryzen 5 9600X":    return 72;
            case "Ryzen 7 7800X3D":  return 88;
            case "Ryzen 7 7700X":    return 71;
            case "Ryzen 5 7600X":    return 67;
            case "Ryzen 5 7500F":    return 62;
            case "Ryzen 7 5800X3D":  return 68;
            case "Ryzen 7 5800X":    return 54;
            case "Ryzen 7 5700X3D":  return 63;
            case "Ryzen 7 5700X":    return 51;
            case "Ryzen 7 5700G":    return 45;
            case "Ryzen 5 5600X":    return 50;
            case "Ryzen 5 5600":     return 48;
            case "Ryzen 5 5600GT":   return 45;
            case "Ryzen 5 5600G":    return 42;
            case "Ryzen 5 5500":     return 40;
            case "Ryzen 7 3700X":    return 38;
            case "Ryzen 5 3600":     return 34;
            case "Ryzen 5 2600":     return 26;
            case "Core i5-14600KF":  return 76;
            case "Core i5-14400F":   return 60;
            case "Core i5-13400F":   return 56;
            case "Core i5-12400F":   return 49;
            case "Core i3-12100F":   return 40;
            case "Core i5-11400F":   return 42;
            case "Core i5-10400F":   return 34;
            case "Core i5-9400":     return 28;
            default:                 return cpu.getScore() / 2;
        }
    }

    public static int gpuIndex(Part gpu) {
        switch (gpu.getName()) {
            case "RTX 5090 32GB":       return 450;
            case "RTX 5080 16GB":       return 290;
            case "RTX 5070 Ti 16GB":    return 250;
            case "RTX 5070 12GB":       return 200;
            case "RTX 5060 Ti 8GB":     return 138;
            case "RTX 5060 8GB":        return 118;
            case "RTX 5050 8GB":        return 88;
            case "RTX 4070 12GB":       return 165;
            case "RTX 4060 Ti 16GB":    return 122;
            case "RTX 4060 8GB":        return 100;
            case "RTX 3080 12GB":       return 152;
            case "RTX 3070 Ti 8GB":     return 132;
            case "RTX 3070 8GB":        return 120;
            case "RTX 3060 Ti 8GB":     return 113;
            case "RTX 3060 8GB":        return 82;
            case "RTX 3050 6GB":        return 52;
            case "RTX 2060 SUPER 8GB":  return 84;
            case "GTX 1660 SUPER 6GB":  return 62;
            case "GTX 1650 4GB":        return 38;
            case "GTX 1080 Ti 11GB":    return 90;
            case "GTX 1060 5GB":        return 40;
            case "GTX 1050 Ti 4GB":     return 26;
            case "RX 9070 XT 16GB":     return 235;
            case "RX 9070 16GB":        return 205;
            case "RX 9060 XT 8GB":      return 132;
            case "RX 7600 8GB":         return 95;
            case "RX 6700 XT 12GB":     return 118;
            case "RX 6600 8GB":         return 78;
            case "RX 5700 XT 8GB":      return 74;
            case "RX 580 8GB":          return 42;
            default:                    return gpu.getScore();
        }
    }

    private static double resolutionFactor(String res) {
        if (res.equals("4K"))    return 0.42;
        if (res.equals("1440p")) return 0.70;
        return 1.0;
    }

    private static double vramFactor(int vramGb, String res) {
        if (res.equals("4K")) {
            if (vramGb <= 8)  return 0.65;
            if (vramGb <= 12) return 0.90;
        } else if (res.equals("1440p")) {
            if (vramGb <= 4)  return 0.75;
            if (vramGb <= 6)  return 0.90;
        }
        return 1.0;
    }

    public static int cpuFps(Part cpu) {
        return (int) Math.round(cpuIndex(cpu) * CPU_FPS_PER_POINT);
    }

    public static int gpuFps(GPU gpu, String res) {
        return (int) Math.round(gpuIndex(gpu) * GPU_FPS_PER_POINT
                * resolutionFactor(res) * vramFactor(gpu.getVramGb(), res));
    }

    public static String bar(int value, int max) {
        int filled = (int) Math.round(value * 20.0 / max);
        return "[" + GameUtil.repeat('#', filled) + GameUtil.repeat('-', 20 - filled) + "]";
    }
}

final class Catalog {

    private Catalog() {
    }

    public static Part[] getOptions(int type) {
        switch (type) {
            case 0:
                return new Part[] {
                    new CPU("Ryzen 9 9950X3D", 39995, "AMD", "AM5", 16, 32, 170),
                    new CPU("Ryzen 7 9850X3D", 31500, "AMD", "AM5", 8, 16, 120),
                    new CPU("Ryzen 7 9800X3D", 28500, "AMD", "AM5", 8, 16, 120),
                    new CPU("Ryzen 7 9700X", 16650, "AMD", "AM5", 8, 16, 65),
                    new CPU("Ryzen 5 9600X", 12250, "AMD", "AM5", 6, 12, 65),
                    new CPU("Ryzen 7 7800X3D", 19795, "AMD", "AM5", 8, 16, 120),
                    new CPU("Ryzen 7 7700X", 16900, "AMD", "AM5", 8, 16, 105),
                    new CPU("Ryzen 5 7600X", 12450, "AMD", "AM5", 6, 12, 105),
                    new CPU("Ryzen 5 7500F", 9295, "AMD", "AM5", 6, 12, 65),
                    new CPU("Ryzen 7 5800X3D", 18500, "AMD", "AM4", 8, 16, 105),
                    new CPU("Ryzen 7 5800X", 11200, "AMD", "AM4", 8, 16, 105),
                    new CPU("Ryzen 7 5700X3D", 13800, "AMD", "AM4", 8, 16, 105),
                    new CPU("Ryzen 7 5700X", 9500, "AMD", "AM4", 8, 16, 65),
                    new CPU("Ryzen 7 5700G", 8900, "AMD", "AM4", 8, 16, 65),
                    new CPU("Ryzen 5 5600X", 7650, "AMD", "AM4", 6, 12, 65),
                    new CPU("Ryzen 5 5600", 6990, "AMD", "AM4", 6, 12, 65),
                    new CPU("Ryzen 5 5600GT", 6850, "AMD", "AM4", 6, 12, 65),
                    new CPU("Ryzen 5 5600G", 6750, "AMD", "AM4", 6, 12, 65),
                    new CPU("Ryzen 5 5500", 5200, "AMD", "AM4", 6, 12, 65),
                    new CPU("Ryzen 7 3700X", 8500, "AMD", "AM4", 8, 16, 65),
                    new CPU("Ryzen 5 3600", 4600, "AMD", "AM4", 6, 12, 65),
                    new CPU("Ryzen 5 2600", 3800, "AMD", "AM4", 6, 12, 65),
                    new CPU("Core i5-14600KF", 14950, "Intel", "LGA1700", 14, 20, 125),
                    new CPU("Core i5-14400F", 9800, "Intel", "LGA1700", 10, 16, 65),
                    new CPU("Core i5-13400F", 10500, "Intel", "LGA1700", 10, 16, 65),
                    new CPU("Core i5-12400F", 7200, "Intel", "LGA1700", 6, 12, 65),
                    new CPU("Core i3-12100F", 4750, "Intel", "LGA1700", 4, 8, 58),
                    new CPU("Core i5-11400F", 6200, "Intel", "LGA1200", 6, 12, 65),
                    new CPU("Core i5-10400F", 5400, "Intel", "LGA1200", 6, 12, 65),
                    new CPU("Core i5-9400", 4900, "Intel", "LGA1151", 6, 6, 65)
                };
            case 1:
                return new Part[] {
                    new Motherboard("Prime A520M-K", 3250, "ASUS", "AM4", "DDR4", "mATX"),
                    new Motherboard("Prime H610M-K D4", 4550, "ASUS", "LGA1700", "DDR4", "mATX"),
                    new Motherboard("B550M-A Pro", 4750, "MSI", "AM4", "DDR4", "mATX"),
                    new Motherboard("B550M Pro-VDH WiFi", 6050, "MSI", "AM4", "DDR4", "mATX"),
                    new Motherboard("B650M Gaming WiFi", 7050, "Gigabyte", "AM5", "DDR5", "mATX"),
                    new Motherboard("B550 Gaming Plus", 7800, "MSI", "AM4", "DDR4", "ATX"),
                    new Motherboard("B760 Gaming Plus WiFi DDR4", 8900, "MSI", "LGA1700", "DDR4", "ATX"),
                    new Motherboard("B650M Gaming Plus WiFi", 9200, "MSI", "AM5", "DDR5", "mATX"),
                    new Motherboard("B850M Eagle WiFi", 12100, "Gigabyte", "AM5", "DDR5", "mATX"),
                    new Motherboard("TUF Gaming B850M-Plus WiFi", 15990, "ASUS", "AM5", "DDR5", "mATX")
                };
            case 2:
                return new Part[] {
                    new RAM("Fury Beast 8GB 3200", 3300, "Kingston", "DDR4", 8, 3200, false, 5),
                    new RAM("Fury Beast 16GB 3200", 6500, "Kingston", "DDR4", 16, 3200, false, 6),
                    new RAM("Vengeance LPX 16GB 3200", 6900, "Corsair", "DDR4", 16, 3200, false, 6),
                    new RAM("T-Force Delta RGB 16GB 3200", 9350, "TeamGroup", "DDR4", 16, 3200, true, 7),
                    new RAM("Ripjaws V 32GB 3200", 11990, "G.Skill", "DDR4", 32, 3200, false, 7),
                    new RAM("Vengeance RGB Pro 32GB 3600", 13500, "Corsair", "DDR4", 32, 3600, true, 8),
                    new RAM("XPG Lancer Blade 16GB 6000", 14799, "ADATA", "DDR5", 16, 6000, false, 7),
                    new RAM("Fury Beast 16GB 6000", 15200, "Kingston", "DDR5", 16, 6000, false, 7),
                    new RAM("XPG Lancer Blade 32GB 6000", 22799, "ADATA", "DDR5", 32, 6000, false, 8),
                    new RAM("Trident Z5 RGB 32GB 6000", 25500, "G.Skill", "DDR5", 32, 6000, true, 9)
                };
            case 3:
                return new Part[] {
                    new GPU("RTX 5090 32GB", 145000, "NVIDIA", 32, 575),
                    new GPU("RTX 5080 16GB", 74000, "NVIDIA", 16, 360),
                    new GPU("RTX 5070 Ti 16GB", 58500, "NVIDIA", 16, 300),
                    new GPU("RTX 5070 12GB", 47850, "NVIDIA", 12, 250),
                    new GPU("RTX 5060 Ti 8GB", 34500, "NVIDIA", 8, 180),
                    new GPU("RTX 5060 8GB", 22999, "NVIDIA", 8, 145),
                    new GPU("RTX 5050 8GB", 17999, "NVIDIA", 8, 130),
                    new GPU("RTX 4070 12GB", 38500, "NVIDIA", 12, 200),
                    new GPU("RTX 4060 Ti 16GB", 31900, "NVIDIA", 16, 165),
                    new GPU("RTX 4060 8GB", 20500, "NVIDIA", 8, 115),
                    new GPU("RTX 3080 12GB", 28500, "NVIDIA", 12, 350),
                    new GPU("RTX 3070 Ti 8GB", 21500, "NVIDIA", 8, 290),
                    new GPU("RTX 3070 8GB", 18500, "NVIDIA", 8, 220),
                    new GPU("RTX 3060 Ti 8GB", 16500, "NVIDIA", 8, 200),
                    new GPU("RTX 3060 8GB", 14500, "NVIDIA", 8, 170),
                    new GPU("RTX 3050 6GB", 12390, "NVIDIA", 6, 70),
                    new GPU("RTX 2060 SUPER 8GB", 11800, "NVIDIA", 8, 175),
                    new GPU("GTX 1660 SUPER 6GB", 9500, "NVIDIA", 6, 125),
                    new GPU("GTX 1650 4GB", 7200, "NVIDIA", 4, 75),
                    new GPU("GTX 1080 Ti 11GB", 14200, "NVIDIA", 11, 250),
                    new GPU("GTX 1060 5GB", 6800, "NVIDIA", 5, 120),
                    new GPU("GTX 1050 Ti 4GB", 5500, "NVIDIA", 4, 75),
                    new GPU("RX 9070 XT 16GB", 52499, "AMD", 16, 304),
                    new GPU("RX 9070 16GB", 45500, "AMD", 16, 220),
                    new GPU("RX 9060 XT 8GB", 24999, "AMD", 8, 160),
                    new GPU("RX 7600 8GB", 20499, "AMD", 8, 165),
                    new GPU("RX 6700 XT 12GB", 19500, "AMD", 12, 230),
                    new GPU("RX 6600 8GB", 12950, "AMD", 8, 132),
                    new GPU("RX 5700 XT 8GB", 10800, "AMD", 8, 225),
                    new GPU("RX 580 8GB", 8140, "AMD", 8, 185)
                };
            case 4:
                return new Part[] {
                    new Storage("Legend 710 256GB NVMe", 3050, "ADATA", 250, true, 4),
                    new Storage("NV3 1TB PCIe 4.0", 3750, "Kingston", 1000, true, 6),
                    new Storage("Blue SA510 500GB SATA", 3900, "WD", 500, false, 4),
                    new Storage("Legend 860 500GB Gen4", 5500, "ADATA", 500, true, 6),
                    new Storage("BX500 1TB SATA", 5800, "Crucial", 1000, false, 5),
                    new Storage("Blue SN580 1TB", 7500, "WD", 1000, true, 7),
                    new Storage("P400 Lite 1TB", 8200, "Patriot", 1000, true, 7),
                    new Storage("Legend 860 1TB Gen4", 10200, "ADATA", 1000, true, 8),
                    new Storage("990 Pro 1TB", 12000, "Samsung", 1000, true, 9),
                    new Storage("T-Force 2TB Gen4", 14499, "TeamGroup", 2000, true, 8)
                };
            case 5:
                return new Part[] {
                    new PSU("Aura GP550", 1450, "Gamdias", 550, 4),
                    new PSU("STC 600W", 2399, "Cougar", 600, 5),
                    new PSU("P650SS Silver ATX 3.0", 3000, "Gigabyte", 650, 6),
                    new PSU("Atlas 650W Bronze", 3200, "Cougar", 650, 6),
                    new PSU("MAG A650BN", 3600, "MSI", 650, 6),
                    new PSU("CX650", 4000, "Corsair", 650, 6),
                    new PSU("MWE 750 Bronze V2", 5200, "Cooler Master", 750, 7),
                    new PSU("RM750e Gold", 7500, "Corsair", 750, 8),
                    new PSU("Focus GX-850 Gold", 9000, "Seasonic", 850, 9),
                    new PSU("RM1000e Gold", 12500, "Corsair", 1000, 9)
                };
            case 6:
                return new Part[] {
                    new PCCase("Lite X220", 1100, "InPlay", "Micro Tower", "mATX", 4, false),
                    new PCCase("Aura GC9M ARGB", 1500, "Gamdias", "Micro Tower", "mATX", 5, true),
                    new PCCase("Cyborg 6-Fan", 2365, "Keytech", "Micro Tower", "mATX", 6, true),
                    new PCCase("Athena M4M Wood", 2999, "Gamdias", "Micro Tower", "mATX", 7, false),
                    new PCCase("Air 903 Max", 3300, "Montech", "Mid Tower", "ATX", 8, true),
                    new PCCase("H5 Flow", 4500, "NZXT", "Mid Tower", "ATX", 7, false),
                    new PCCase("MAG Pano M100R PZ", 4799, "MSI", "Micro Tower", "mATX", 7, true),
                    new PCCase("4000D Airflow", 5800, "Corsair", "Mid Tower", "ATX", 8, false),
                    new PCCase("Lancool 216", 6800, "Lian Li", "Mid Tower", "ATX", 9, false),
                    new PCCase("H9 Flow", 8500, "NZXT", "Mid Tower", "ATX", 8, false)
                };
            case 7:
                return new Part[] {
                    new Monitor("22B2H 22in 60Hz", 3200, "AOC", 3, 22, 60, "1080p"),
                    new Monitor("24B2XH 24in 75Hz", 4300, "AOC", 4, 24, 75, "1080p"),
                    new Monitor("SA242Y E 24in 100Hz", 4800, "Acer", 5, 24, 100, "1080p"),
                    new Monitor("A27i 27in 100Hz", 6800, "Xiaomi", 5, 27, 100, "1080p"),
                    new Monitor("24G2SP 24in 165Hz", 8000, "AOC", 7, 24, 165, "1080p"),
                    new Monitor("G274QPF-QD 27in QHD", 13000, "MSI", 8, 27, 170, "1440p"),
                    new Monitor("Odyssey G5 27in QHD", 14500, "Samsung", 8, 27, 165, "1440p"),
                    new Monitor("TUF VG27AQ3A 27in QHD", 15000, "ASUS", 8, 27, 180, "1440p"),
                    new Monitor("27UP600 27in 4K", 16500, "LG", 8, 27, 60, "4K"),
                    new Monitor("M27Q X 27in QHD", 17500, "Gigabyte", 9, 27, 240, "1440p")
                };
            case 8:
                return new Part[] {
                    new Mouse("B100", 350, "Logitech", 3, 1000, false),
                    new Mouse("M602 Griffin", 700, "Redragon", 5, 7200, true),
                    new Mouse("G102", 950, "Logitech", 6, 8000, true),
                    new Mouse("DeathAdder Essential", 1400, "Razer", 6, 6400, false),
                    new Mouse("G304 Wireless", 1900, "Logitech", 7, 12000, false),
                    new Mouse("G502 Hero", 2700, "Logitech", 8, 25600, true),
                    new Mouse("Viper V3 HyperSpeed", 3200, "Razer", 8, 30000, false),
                    new Mouse("Basilisk V3", 3500, "Razer", 8, 26000, true),
                    new Mouse("Basilisk V3 Pro", 8500, "Razer", 9, 35000, true),
                    new Mouse("G Pro X Superlight 2", 8500, "Logitech", 10, 44000, false)
                };
            case 9:
                return new Part[] {
                    new Keyboard("K120", 450, "Logitech", 3, false, false),
                    new Keyboard("K552 Kumara RGB", 1800, "Redragon", 6, true, true),
                    new Keyboard("K617 Fizz 60%", 1900, "Redragon", 6, true, true),
                    new Keyboard("G213 Prodigy", 2500, "Logitech", 6, false, true),
                    new Keyboard("RK61", 2800, "Royal Kludge", 7, true, true),
                    new Keyboard("K2", 4200, "Keychron", 8, true, true),
                    new Keyboard("BlackWidow V3", 5200, "Razer", 8, true, true),
                    new Keyboard("K8 Pro", 5500, "Keychron", 9, true, true),
                    new Keyboard("G Pro X", 6500, "Logitech", 9, true, true),
                    new Keyboard("60HE", 10500, "Wooting", 10, true, false)
                };
            default:
                return new Part[] {
                    new CPUCooler("AG200", 700, "DeepCool", "AM4/AM5/LGA1700", 100, 4, false),
                    new CPUCooler("Assassin X 120 R SE", 1000, "Thermalright", "AM4/AM5/LGA1700", 180, 6, false),
                    new CPUCooler("SE-214-XT ARGB", 1200, "ID-Cooling", "AM4/AM5/LGA1700", 180, 6, true),
                    new CPUCooler("Hyper 212 Spectrum V3", 1500, "Cooler Master", "AM4/AM5/LGA1700", 150, 6, true),
                    new CPUCooler("AK400", 1900, "DeepCool", "AM4/AM5/LGA1700", 220, 7, false),
                    new CPUCooler("Peerless Assassin 120 SE", 2400, "Thermalright", "AM4/AM5/LGA1700", 245, 8, false),
                    new CPUCooler("AK620", 3800, "DeepCool", "AM4/AM5/LGA1700", 260, 9, false),
                    new CPUCooler("LS520 SE 240mm AIO", 4600, "DeepCool", "AM4/AM5/LGA1700", 240, 8, true),
                    new CPUCooler("Liquid Freezer III 240", 6500, "Arctic", "AM4/AM5/LGA1700", 300, 9, false),
                    new CPUCooler("Kraken 280 RGB", 7000, "NZXT", "AM4/AM5/LGA1700", 300, 10, true)
                };
        }
    }
}

final class GameUtil {
    public static final String RED    = "\033[31m";
    public static final String GREEN  = "\033[32m";
    public static final String YELLOW = "\033[33m";
    public static final String RESET  = "\033[0m";
    public static final String GOLD   = "\033[38;5;220m";
    public static final String CYAN   = "\033[36m";
    public static final String LIGHT_BLUE = "\033[96m";
    public static final String ORANGE = "\033[38;5;208m";
    public static final String PINK   = "\033[38;5;213m";


    private GameUtil() {
    }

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

    public static void line(String title, String color) {
        line();
        int spaces = (WIDTH - title.length()) / 2;
        System.out.println(repeat(' ', spaces) + color + title + GameUtil.RESET);
        line();
    }

    public static void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    } 

    public static String formatMoney(double amount) {
        return "PHP " + String.format("%,.0f", amount);
    }

    public static String formatMoney(int amount) {
        return "PHP " + String.format("%,d", amount);
    }

    public static double applyDiscount(double price) {
        price = price * 0.90;
        return price;
    }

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
                
            }
            System.out.println("  Please enter a number of at least " + min + ".");
        }
    }
}
