import java.awt.*;
import java.awt.event.*;
import java.util.Random;

/**
 * Digital Communication Signal Simulator
 * Core Java + AWT only. No external libraries required.
 *
 * Supports coherent ASK, BFSK and BPSK modulation/demodulation
 * over an AWGN channel, with BER measurement.
 */
public class Main extends Frame {
    private final Choice modulationChoice = new Choice();
    private final TextField snrField = new TextField("5", 6);
    private final TextField bitCountField = new TextField("300000000", 12);
    private final TextField frameSizeField = new TextField("8", 6);
    private final Button simulateButton = new Button("Run Packet Simulation");
    private final Label statusLabel = new Label("Configure 300 million bits in 8-byte frames and run the packet simulation.");

    private final SignalCanvas signalCanvas = new SignalCanvas();
    private final TextArea resultsArea = new TextArea("", 8, 48, TextArea.SCROLLBARS_VERTICAL_ONLY);

    public Main() {
        super("Digital Communication Packet Simulator");
        setLayout(new BorderLayout(8, 8));
        setBackground(new Color(238, 242, 247));

        Panel controls = new Panel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        controls.setBackground(new Color(225, 233, 243));

        modulationChoice.add("ASK");
        modulationChoice.add("BFSK");
        modulationChoice.add("BPSK");

        controls.add(new Label("Modulation:"));
        controls.add(modulationChoice);
        controls.add(new Label("SNR (dB, -30 to 30):"));
        controls.add(snrField);
        controls.add(new Label("Number of bits:"));
        controls.add(bitCountField);
        controls.add(new Label("Frame size (bytes):"));
        controls.add(frameSizeField);
        controls.add(simulateButton);

        add(controls, BorderLayout.NORTH);
        add(signalCanvas, BorderLayout.CENTER);

        Panel bottom = new Panel(new BorderLayout(5, 5));
        bottom.add(statusLabel, BorderLayout.NORTH);
        resultsArea.setEditable(false);
        resultsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        bottom.add(resultsArea, BorderLayout.CENTER);
        bottom.setPreferredSize(new Dimension(900, 210));
        add(bottom, BorderLayout.SOUTH);

        simulateButton.addActionListener(e -> runSimulation());
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                dispose();
                System.exit(0);
            }
        });

        setSize(1120, 760);
        setMinimumSize(new Dimension(880, 640));
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void runSimulation() {
        try {
            double snrDb = Double.parseDouble(snrField.getText().trim());
            long requestedBits = Long.parseLong(bitCountField.getText().trim().replace("_", ""));
            int frameBytes = Integer.parseInt(frameSizeField.getText().trim());

            if (requestedBits < 64 || requestedBits > 300_000_000L) {
                throw new IllegalArgumentException("Number of bits must be between 64 and 300,000,000.");
            }
            if (frameBytes < 1 || frameBytes > 1024) {
                throw new IllegalArgumentException("Frame size must be between 1 and 1024 bytes.");
            }
            if (snrDb < -30 || snrDb > 30) {
                throw new IllegalArgumentException("SNR must be between -30 dB and 30 dB.");
            }

            int frameBits = frameBytes * 8;
            long effectiveBits = requestedBits / frameBits * frameBits;
            if (effectiveBits == 0) {
                throw new IllegalArgumentException("Choose at least one complete frame.");
            }

            String scheme = modulationChoice.getSelectedItem();
            simulateButton.setEnabled(false);
            statusLabel.setText("Processing " + String.format("%,d", effectiveBits)
                    + " bits in " + String.format("%,d", effectiveBits / frameBits)
                    + " frames...");

            new Thread(() -> {
                try {
                    SimulationResult result = CommunicationSimulator.simulate(
                            scheme, snrDb, effectiveBits, frameBytes);
                    EventQueue.invokeLater(() -> {
                        signalCanvas.setResult(result);
                        StringBuilder report = new StringBuilder();
                        report.append("MODULATION SCHEME : ").append(scheme).append('\n');
                        report.append(String.format("INPUT SNR         : %.2f dB%n", snrDb));
                        report.append("FRAME SIZE        : ").append(frameBytes).append(" bytes (")
                                .append(frameBits).append(" bits)\n");
                        report.append("BITS PROCESSED    : ").append(String.format("%,d%n", result.effectiveBits));
                        report.append("PACKETS/FRAMES    : ").append(String.format("%,d%n", result.frameCount));
                        report.append("FRAMES WITH ERROR : ").append(String.format("%,d%n", result.framesWithErrors));
                        report.append("TOTAL BIT ERRORS  : ").append(String.format("%,d / %,d%n",
                                result.bitErrors, result.effectiveBits));
                        report.append(String.format("BIT ERROR RATE    : %.8f%n", result.ber));
                        report.append(String.format("PACKET ERROR RATE : %.8f%n", result.per));
                        report.append(String.format("ERROR SUMMARY     : %s-SNR test completed%n",
                                snrDb < 0 ? "Negative" : "Positive"));
                        report.append("\nPreview: first 64 received bits with AWGN noise.");
                        report.append("\nTX PREVIEW        : ").append(bitsToString(result.transmittedBits));
                        report.append("\nRX PREVIEW        : ").append(bitsToString(result.receivedBits));
                        resultsArea.setText(report.toString());
                        statusLabel.setText("Packet simulation complete. "
                                + String.format("%,d", result.frameCount) + " frames processed.");
                        simulateButton.setEnabled(true);
                    });
                } catch (Exception ex) {
                    EventQueue.invokeLater(() -> {
                        statusLabel.setText("Simulation failed: " + ex.getMessage());
                        simulateButton.setEnabled(true);
                    });
                }
            }, "packet-simulation").start();
        } catch (NumberFormatException ex) {
            statusLabel.setText("Please enter valid numeric values for SNR, bits, and frame size.");
        } catch (IllegalArgumentException ex) {
            statusLabel.setText(ex.getMessage());
        }
    }

    private String bitsToString(int[] bits) {
        StringBuilder s = new StringBuilder();
        for (int bit : bits) s.append(bit);
        return s.toString();
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(Main::new);
    }
}

class SimulationResult {
    final int[] transmittedBits;
    final int[] receivedBits;
    final double[] transmittedSignal;
    final double[] receivedSignal;
    final int samplesPerBit;
    final long effectiveBits;
    final long frameCount;
    final long framesWithErrors;
    final long bitErrors;
    final double ber;
    final double per;
    final String scheme;
    final double snrDb;
    final int frameBytes;

    SimulationResult(int[] txBits, int[] rxBits, double[] tx, double[] rx,
                     int samplesPerBit, long effectiveBits, long frameCount,
                     long framesWithErrors, long errors, String scheme,
                     double snrDb, int frameBytes) {
        this.transmittedBits = txBits;
        this.receivedBits = rxBits;
        this.transmittedSignal = tx;
        this.receivedSignal = rx;
        this.samplesPerBit = samplesPerBit;
        this.effectiveBits = effectiveBits;
        this.frameCount = frameCount;
        this.framesWithErrors = framesWithErrors;
        this.bitErrors = errors;
        this.ber = effectiveBits == 0 ? 0.0 : (double) errors / effectiveBits;
        this.per = frameCount == 0 ? 0.0 : (double) framesWithErrors / frameCount;
        this.scheme = scheme;
        this.snrDb = snrDb;
        this.frameBytes = frameBytes;
    }
}

class CommunicationSimulator {
    private static final int SAMPLES_PER_BIT = 100;
    private static final double AMPLITUDE = 1.0;
    private static final double CARRIER_CYCLES = 5.0;

    static SimulationResult simulate(String scheme, double snrDb,
                                     long effectiveBits, int frameBytes) {
        Random random = new Random();
        int frameBits = frameBytes * 8;
        long frameCount = effectiveBits / frameBits;

        double snrLinear = Math.pow(10.0, snrDb / 10.0);
        double averageSignalPower = "ASK".equals(scheme) ? 0.25 : 0.50;
        double noisePower = averageSignalPower / snrLinear;

        long bitErrors = 0;
        long framesWithErrors = 0;

        for (long frame = 0; frame < frameCount; frame++) {
            boolean frameError = false;

            for (int position = 0; position < frameBits; position++) {
                int transmittedBit = random.nextBoolean() ? 1 : 0;
                int receivedBit;

                if ("ASK".equals(scheme)) {
                    double correlation = transmittedBit == 1
                            ? 50.0 : 0.0;
                    double observed = correlation
                            + random.nextGaussian() * Math.sqrt(noisePower * 50.0);
                    receivedBit = observed >= 25.0 ? 1 : 0;
                } else if ("BPSK".equals(scheme)) {
                    double correlation = transmittedBit == 1 ? 50.0 : -50.0;
                    double observed = correlation
                            + random.nextGaussian() * Math.sqrt(noisePower * 50.0);
                    receivedBit = observed >= 0.0 ? 1 : 0;
                } else {
                    double correlation = transmittedBit == 1 ? 50.0 : -50.0;
                    double observed = correlation
                            + random.nextGaussian() * Math.sqrt(noisePower * 100.0);
                    receivedBit = observed >= 0.0 ? 1 : 0;
                }

                if (transmittedBit != receivedBit) {
                    bitErrors++;
                    frameError = true;
                }
            }

            if (frameError) {
                framesWithErrors++;
            }
        }

        int previewBitCount = Math.min(64, frameBits);
        int[] previewTx = new int[previewBitCount];
        int[] previewRx = new int[previewBitCount];
        double[] previewClean = new double[previewBitCount * SAMPLES_PER_BIT];
        double[] previewReceived = new double[previewBitCount * SAMPLES_PER_BIT];

        Random previewRandom = new Random(731947);
        for (int i = 0; i < previewBitCount; i++) {
            previewTx[i] = previewRandom.nextBoolean() ? 1 : 0;

            for (int n = 0; n < SAMPLES_PER_BIT; n++) {
                double t = (double) n / SAMPLES_PER_BIT;
                double clean;

                if ("ASK".equals(scheme)) {
                    clean = previewTx[i] == 1
                            ? AMPLITUDE * Math.sin(2 * Math.PI * CARRIER_CYCLES * t)
                            : 0.0;
                } else if ("BPSK".equals(scheme)) {
                    clean = (previewTx[i] == 1 ? 1.0 : -1.0)
                            * AMPLITUDE * Math.sin(2 * Math.PI * CARRIER_CYCLES * t);
                } else {
                    double cycles = previewTx[i] == 1 ? CARRIER_CYCLES : 2.0 * CARRIER_CYCLES;
                    clean = AMPLITUDE * Math.sin(2 * Math.PI * cycles * t);
                }

                previewClean[i * SAMPLES_PER_BIT + n] = clean;
                previewReceived[i * SAMPLES_PER_BIT + n] = clean
                        + previewRandom.nextGaussian() * Math.sqrt(noisePower);
            }

            double matchedFilter = 0.0;
            if ("ASK".equals(scheme)) {
                for (int n = 0; n < SAMPLES_PER_BIT; n++) {
                    double t = (double) n / SAMPLES_PER_BIT;
                    matchedFilter += previewReceived[i * SAMPLES_PER_BIT + n]
                            * Math.sin(2 * Math.PI * CARRIER_CYCLES * t);
                }
                previewRx[i] = matchedFilter >= 25.0 ? 1 : 0;
            } else if ("BPSK".equals(scheme)) {
                for (int n = 0; n < SAMPLES_PER_BIT; n++) {
                    double t = (double) n / SAMPLES_PER_BIT;
                    matchedFilter += previewReceived[i * SAMPLES_PER_BIT + n]
                            * Math.sin(2 * Math.PI * CARRIER_CYCLES * t);
                }
                previewRx[i] = matchedFilter >= 0.0 ? 1 : 0;
            } else {
                double metric0 = 0.0;
                double metric1 = 0.0;
                for (int n = 0; n < SAMPLES_PER_BIT; n++) {
                    double t = (double) n / SAMPLES_PER_BIT;
                    double sample = previewReceived[i * SAMPLES_PER_BIT + n];
                    metric0 += sample * Math.sin(2 * Math.PI * CARRIER_CYCLES * t);
                    metric1 += sample * Math.sin(2 * Math.PI * 2.0 * CARRIER_CYCLES * t);
                }
                previewRx[i] = matchedFilterComparison(metric0, metric1);
            }
        }

        return new SimulationResult(previewTx, previewRx, previewClean, previewReceived,
                SAMPLES_PER_BIT, effectiveBits, frameCount, framesWithErrors,
                bitErrors, scheme, snrDb, frameBytes);
    }

    private static int matchedFilterComparison(double metric0, double metric1) {
        return Math.abs(metric0) > Math.abs(metric1) ? 1 : 0;
    }
}

class SignalCanvas extends Canvas {
    private SimulationResult result;
    private final Color background = new Color(247, 249, 252);

    SignalCanvas() {
        setBackground(background);
    }

    void setResult(SimulationResult result) {
        this.result = result;
        repaint();
    }

    @Override
    public void paint(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g.setColor(background);
        g.fillRect(0, 0, w, h);

        g.setColor(new Color(25, 51, 77));
        g.fillRoundRect(16, 12, w - 32, 42, 14, 14);
        g.setFont(new Font("SansSerif", Font.BOLD, 15));
        g.setColor(Color.WHITE);

        if (result == null) {
            g.drawString("Digital Communication Packet Simulator", 32, 39);
            g.setColor(new Color(85, 102, 123));
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g.drawString("Select ASK, BFSK, or BPSK. Run a full-frame AWGN simulation.", 32, 85);
            return;
        }

        g.drawString(result.scheme + "  |  " + String.format("%.1f dB", result.snrDb)
                + "  |  " + result.frameBytes + " bytes/frame"
                + "  |  " + String.format("%,d bits", result.effectiveBits), 32, 39);

        int left = 65;
        int right = w - 25;
        int plotWidth = Math.max(100, right - left);
        int panelHeight = (h - 120) / 2;
        drawPlot(g, result.transmittedSignal, left, 78, plotWidth, panelHeight,
                "64-BIT PREVIEW - TRANSMITTED SIGNAL", new Color(33, 111, 184));
        drawPlot(g, result.receivedSignal, left, 98 + panelHeight, plotWidth, panelHeight,
                "64-BIT PREVIEW - RECEIVED SIGNAL WITH AWGN", new Color(220, 92, 66));

        g.setColor(new Color(70, 82, 98));
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.drawString(String.format("Frames: %,d  |  Frames with errors: %,d  |  BER: %.8f  |  PER: %.8f",
                result.frameCount, result.framesWithErrors, result.ber, result.per), left,
                h - 10);
    }

    private void drawPlot(Graphics2D g, double[] data, int x, int y, int width, int height,
                          String title, Color lineColor) {
        g.setColor(new Color(45, 55, 70));
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        g.drawString(title, x, y - 12);

        g.setColor(new Color(255, 255, 255));
        g.fillRoundRect(x - 8, y - 6, width + 16, height + 22, 10, 10);

        int mid = y + height / 2;
        g.setColor(new Color(225, 230, 237));
        for (int k = 0; k <= 4; k++) {
            int gy = y + k * height / 4;
            g.drawLine(x, gy, x + width, gy);
        }
        g.setColor(new Color(145, 155, 168));
        g.drawLine(x, mid, x + width, mid);

        int visibleSamples = Math.min(data.length, 2400);
        int step = Math.max(1, data.length / visibleSamples);
        double max = 1.0;
        for (int i = 0; i < data.length; i += step) max = Math.max(max, Math.abs(data[i]));
        double scale = (height * 0.42) / max;

        g.setColor(lineColor);
        g.setStroke(new BasicStroke(1.35f));
        int previousX = x;
        int previousY = mid - (int) (data[0] * scale);
        for (int i = step; i < data.length; i += step) {
            int px = x + (int) ((double) i / (data.length - 1) * width);
            int py = mid - (int) (data[i] * scale);
            g.drawLine(previousX, previousY, px, py);
            previousX = px;
            previousY = py;
        }

        g.setColor(new Color(110, 120, 135));
        g.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g.drawString("0", x - 18, mid + 4);
        g.drawString("Samples →", x + width - 70, y + height + 12);
    }
}
