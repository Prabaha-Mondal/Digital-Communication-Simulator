Digital Communication Packet Simulator
A graphical digital communication simulation application developed using
Core Java and AWT. The project demonstrates digital modulation,
transmission through an Additive White Gaussian Noise (AWGN) channel,
demodulation, and communication performance analysis.
Overview
The simulator supports three digital modulation techniques:
Amplitude Shift Keying (ASK)
Binary Frequency Shift Keying (BFSK)
Binary Phase Shift Keying (BPSK)
Users can configure the modulation scheme, signal-to-noise ratio (SNR),
number of bits, and frame size. The application performs a packet-level
simulation and displays transmitted and received waveform previews.
Features
ASK, BFSK and BPSK: Simulates three commonly used digital
modulation schemes.
AWGN channel model: Models the effect of Gaussian channel noise.
Demodulation: Uses correlation-based detection to estimate
transmitted bits.
Bit Error Rate (BER): Reports the fraction of bits received
incorrectly.
Packet Error Rate (PER): Reports the fraction of frames
containing one or more bit errors.
Configurable parameters: Set SNR, total number of bits, and
frame size.
Waveform visualization: Displays clean transmitted and noisy
received signal previews.
Large-scale packet simulation: Processes a configurable number
of bits in frames.
Technologies Used
Java (JDK 8 or later)
Abstract Window Toolkit (AWT)
Java Graphics API
Java standard math and utility libraries
No external libraries or build tools are required.
Application Screenshots
Add your actual application screenshots to a folder named `screenshots`
in the repository.
ASK Modulation
![ASK simulation](screenshots/ASK.png)
BFSK Modulation
![BFSK simulation](screenshots/BFSK.png)
BPSK Modulation
![BPSK simulation](screenshots/BPSK.png)
Simulation Parameters
Parameter           Supported values
---
Modulation scheme   ASK, BFSK, BPSK
SNR                 -30 dB to +30 dB
Number of bits      64 to 300,000,000
Frame size          1 to 1,024 bytes
Channel model       AWGN
Performance Metrics
Bit Error Rate (BER)
The ratio of incorrectly received bits to the total number of simulated
bits.
`BER = Total bit errors / Total bits`
Packet Error Rate (PER)
The ratio of frames containing at least one bit error to the total
number of simulated frames.
`PER = Frames with errors / Total frames`
How to Run
Requirements
JDK 8 or later
A computer with a graphical desktop environment
Compile
Open a terminal in the directory containing `Main.java` and run:
``` bash
javac Main.java
```
Execute
``` bash
java Main
```
The simulator window will open. Choose a modulation scheme, enter the
SNR, number of bits, and frame size, then click Run Packet
Simulation.
Project Structure
``` text
Digital-Communication-Simulator/
├── Main.java
├── README.md
└── screenshots/
    ├── ASK.png
    ├── BFSK.png
    └── BPSK.png
```
Add your own captured application screenshots using these exact
filenames for the images to appear in the README.
Concepts Demonstrated
Digital modulation and demodulation
AWGN channel modelling
Signal-to-noise ratio
Correlation-based detection
Bit Error Rate and Packet Error Rate
Signal visualization using Java AWT
Author
Prabaha Mondal  
Electronics and Communication Engineering
