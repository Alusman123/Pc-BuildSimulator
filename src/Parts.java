class CPU extends PoweredPart {

    private String socket;
    private int cores;
    private int threads;

    public CPU(String name, double price, String brand, String socket, int cores,int threads, int watts) {
        super(name, price, brand, watts);
        this.socket = socket;
        this.cores = cores;
        this.threads = threads;
    }

    public String getSocket() { return socket; }
    public int getCores()     { return cores; }
    public int getThreads()   { return threads; }

    @Override
    public String getType() { return "CPU"; }

    @Override
    public int getScore() { return Rateable.clamp(cores * 12); }

    @Override
    protected String extraInfo() {
        return " " + cores + "-core " + threads + "-thread " + socket + super.extraInfo();
    }

    @Override
public void checkCompatibility(Part other) throws IncompatibleException {
    if (other instanceof Motherboard) {
        Motherboard board = (Motherboard) other;
        if (!socket.equals(board.getSocket())) {
            throw new IncompatibleException("CPU socket " + socket
                    + " does not fit motherboard socket " + board.getSocket() + ".");
        }
    } else if (other instanceof CPUCooler) {
        ((CPUCooler) other).check(this);
    }
    }
}

class Motherboard extends Part {

    private String socket;
    private String ramType;
    private String formFactor;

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

class RAM extends Part {

    private String ramType;     // DDR4 or DDR5
    private int sizeGb;
    private int speedMhz;
    private boolean rgb;
    private int quality;
 
        public RAM(String name, double price, String brand, String ramType, int sizeGb,
               int speedMhz, boolean rgb, int quality) {
        super(name, price, brand);
        this.ramType = ramType;
        this.sizeGb = sizeGb;
        this.speedMhz = speedMhz;
        this.rgb = rgb;
        this.quality = quality;
    }

    public String getRamType() { return ramType; }
    public int getSizeGb()     { return sizeGb; }
    public int getSpeedMhz()   { return speedMhz; }
    public boolean isRgb()     { return rgb; }
    public int getQuality()   { return quality; }
    

    @Override
    public String getType() { return "RAM"; }
    

    @Override
    public int getScore() {
        return Rateable.clamp(sizeGb * 2 + quality * 3 + speedMhz / 500);
    }

    @Override
    protected String extraInfo() {
        return " " + sizeGb + "GB " + ramType + "-" + speedMhz + (rgb ? " RGB" : "");
    }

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

    @Override
    public String describe() {
        return super.describe() + " | " + vramGb + "GB VRAM";
    }
}

class Storage extends Part {

    private int sizeGb;
    private boolean nvme;
    private int quality;        // 1 to 10

    public Storage(String name, double price, String brand, int sizeGb, boolean nvme, int quality) {
        super(name, price, brand);
        this.sizeGb = sizeGb;
        this.nvme = nvme;
        this.quality = quality;
    }

    public int getSizeGb()  { return sizeGb; }
    public boolean isNvme() { return nvme; }
    public int getQuality() { return quality; }

    @Override
    public String getType() { return "Storage"; }

    @Override
    public int getScore() {
        return Rateable.clamp(sizeGb / 40 + (nvme ? 15 : 0) + quality * 3);
    }

    @Override
    protected String extraInfo() { return " " + sizeGb + "GB " + (nvme ? "NVMe" : "SATA"); }
}

class PCCase extends Part {

    private String formFactor;  
    private String maxForm;     
    private int airflow;        // 1 to 10
    private boolean rgb;

    public PCCase(String name, double price, String brand, String formFactor,
                  String maxForm, int airflow, boolean rgb) {
        super(name, price, brand);
        this.formFactor = formFactor;
        this.maxForm = maxForm;
        this.airflow = airflow;
        this.rgb = rgb;
    }

    public String getFormFactor() { return formFactor; }
    public String getMaxForm()    { return maxForm; }
    public int getAirflow()       { return airflow; }
    public boolean isRgb()        { return rgb; }

    public boolean canFit(String boardForm) {
        if (boardForm.equals("ATX")) {
            return maxForm.equals("ATX");
        }
        return true;
    }

    @Override
    public String getType() { return "Case"; }

    @Override
    public int getScore() { return Rateable.clamp(airflow * 10); }

    @Override
    protected String extraInfo() {
        return " " + formFactor + " up to " + maxForm + (rgb ? " RGB" : "");
    }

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

class Monitor extends Peripheral {

    private int sizeInch;
    private int refreshHz;
    private String maxResolution; // "1080p", "1440p", or "4K"

    public Monitor(String name, double price, String brand, int quality, int sizeInch, int refreshHz) {
        this(name, price, brand, quality, sizeInch, refreshHz, "1080p");
    }

    public Monitor(String name, double price, String brand, int quality, int sizeInch, int refreshHz, String maxResolution) {
        super(name, price, brand, quality);
        this.sizeInch = sizeInch;
        this.refreshHz = refreshHz;
        this.maxResolution = maxResolution;
    }

    public int getSizeInch()        { return sizeInch; }
    public int getRefreshHz()       { return refreshHz; }
    public String getMaxResolution() { return maxResolution; }

    @Override
    public String getType() { return "Monitor"; }

    @Override
    public int getScore() {
        int resBonus = maxResolution.equals("4K") ? 20 : (maxResolution.equals("1440p") ? 10 : 0);
        return Rateable.clamp(refreshHz / 2 + getQuality() * 3 + resBonus);
    }

    @Override
    protected String extraInfo() { return " " + sizeInch + "in " + maxResolution + " " + refreshHz + "Hz"; }
}

class CPUCooler extends Part {

    private String sockets;     
    private int watts;          // how much CPU heat it can cool
    private int airflow;        // 1 to 10
    private boolean rgb;

    public CPUCooler(String name, double price, String brand, String sockets,
                     int watts, int airflow, boolean rgb) {
        super(name, price, brand);
        this.sockets = sockets;
        this.watts = watts;
        this.airflow = airflow;
        this.rgb = rgb;
    }

    public String getSockets() { return sockets; }
    public int getWatts()      { return watts; }
    public int getAirflow()    { return airflow; }
    public boolean isRgb()     { return rgb; }
    public void check(CPU cpu) throws IncompatibleException {
        if (!sockets.contains(cpu.getSocket())) {
            throw new IncompatibleException("This cooler does not support socket " + cpu.getSocket() + ".");
        }
        if (watts < cpu.getWatts()) {
            throw new IncompatibleException("Cooler is too weak: it handles " + watts
                    + "W but the CPU makes " + cpu.getWatts() + "W of heat.");
        }
    }

    @Override
    public String getType() { return "CPU Cooler"; }

    @Override
    public int getScore() { return Rateable.clamp(airflow * 9 + (rgb ? 5 : 0)); }

    @Override
    protected String extraInfo() { return " " + watts + "W cooling" + (rgb ? " RGB" : ""); }

    @Override
    public void checkCompatibility(Part other) throws IncompatibleException {
        if (other instanceof CPU) {
            check((CPU) other);
        }
    }
}

final class PSU extends Part {

    private int wattage;
    private int quality;        // 1 to 10

    public PSU(String name, double price, String brand, int wattage, int quality) {
        super(name, price, brand);
        this.wattage = wattage;
        this.quality = quality;
    }

    public int getWattage() { return wattage; }
    public int getQuality() { return quality; }

    public boolean canSupply(int neededWatts) {
        return wattage >= neededWatts;
    }

    @Override
    public String getType() { return "PSU"; }

    @Override
    public int getScore() { return Rateable.clamp(wattage / 20 + quality * 5); }

    @Override
    protected String extraInfo() { return " " + wattage + "W"; }
}

class Mouse extends Peripheral {

    private int dpi;
    private boolean rgb;

    public Mouse(String name, double price, String brand, int quality, int dpi, boolean rgb) {
        super(name, price, brand, quality);
        this.dpi = dpi;
        this.rgb = rgb;
    }

    public int getDpi()    { return dpi; }
    public boolean isRgb() { return rgb; }

    @Override
    public String getType() { return "Mouse"; }

    @Override
    public int getScore() { return Rateable.clamp(getQuality() * 10); }

    @Override
    protected String extraInfo() { return " " + dpi + " DPI" + (rgb ? " RGB" : ""); }
}

class Keyboard extends Peripheral {

    private boolean mechanical;
    private boolean rgb;

    public Keyboard(String name, double price, String brand, int quality, boolean mechanical, boolean rgb) {
        super(name, price, brand, quality);
        this.mechanical = mechanical;
        this.rgb = rgb;
    }

    public boolean isMechanical() { return mechanical; }
    public boolean isRgb()        { return rgb; }

    @Override
    public String getType() { return "Keyboard"; }

    @Override
    public int getScore() { return Rateable.clamp(getQuality() * 10 + (mechanical ? 5 : 0)); }

    @Override
    protected String extraInfo() {
        return (mechanical ? " Mechanical" : " Membrane") + (rgb ? " RGB" : "");
    }
}
