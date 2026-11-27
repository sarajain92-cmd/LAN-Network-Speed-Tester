# NetPulse LAN Speed Tester
**High-Performance Gigabit Network Benchmark & Latency Analysis Suite**  
*Course Project 14: LAN Network Speed Tester*  
*Implementation: Individual Independent Development*

---

## 🚀 Overview

**NetPulse** is a professional desktop network benchmarking suite designed to measure, analyze, and visualize high-speed data transmission across Local Area Networks (LAN) and loopback interfaces.

The project consists of two cooperating applications:
1. **NetPulse Server**: A multi-threaded TCP socket daemon that detects local IPv4 interfaces, listens for incoming benchmark streams, and exchanges payload chunks without disk I/O bottlenecks.
2. **NetPulse Client**: A rich graphical benchmark client that conducts **Upload**, **Download**, **Full (All-in-One)**, and **Ping/Jitter** tests, rendering live dynamic speed curves and radial gauges.

In addition, NetPulse includes a **Unified Suite Launcher** that lets you run either application or launch both simultaneously for instant single-computer evaluation.

---

## 🎯 Core Features & Requirements Matrix

| Requirement | Implementation in NetPulse | Status |
| :--- | :--- | :---: |
| **Two Applications (Server ↕ Client)** | Standalone `ServerGUI` and `ClientGUI`, plus unified launcher `NetPulseApp` | ✅ Complete |
| **Upload Speed Test** | Client streams multi-megabyte payloads to server; tracks real-time throughput | ✅ Complete |
| **Download Speed Test** | Server streams payloads to client with zero-disk memory buffer | ✅ Complete |
| **Data Size Selection** | 10 MB, 50 MB, 100 MB, 250 MB, 500 MB, 1000 MB (1 GB), or Custom Size (MB) | ✅ Complete |
| **Transfer Time Measurement** | Nanosecond-precision timing (`System.nanoTime()`), live elapsed & duration | ✅ Complete |
| **Speed Calculation** | Live speed, peak speed, average speed, minimum speed in **Mbps** and **MB/s** | ✅ Complete |
| **Ping & Jitter Benchmark** | Measures Round-Trip Time (RTT) latency and jitter across consecutive pings | ✅ Complete |
| **Test History Persistence** | Persistent file storage (`~/.netpulse/test_history.csv`) with Table & Filter | ✅ Complete |
| **Live Dynamic Graph** | Custom Java 2D canvas with anti-aliasing, gradient fill, grid, dynamic scale | ✅ Complete |
| **Exportable Report** | Exports official **PNG Image Certificate** and **Summary Text Report** | ✅ Complete |
| **Custom App Logo & Icon** | Vector-rendered gauge logo; multi-size `.ico` and 512x512 `.png` | ✅ Complete |
| **Windows Executable & Installer** | Native `NetPulse.exe` (bundled runtime) + Windows Setup Installer | ✅ Complete |

---

## 🛠️ Java Concepts Applied

NetPulse strictly follows object-oriented software engineering principles and incorporates core topics from the advanced Java syllabus:

1. **Socket Programming (`java.net.*`)**:
   - `ServerSocket` with multi-client thread dispatching.
   - `Socket` with `TCP_NODELAY = true` (disables Nagle's algorithm for instant command packet delivery).
   - High-performance streaming with `BufferedInputStream` and `BufferedOutputStream` using 64 KB chunk buffers.
   - Socket timeout handling (`setSoTimeout(15000)`) preventing hang on dropped connections.
2. **Multithreading & Concurrency (`java.util.concurrent.*`)**:
   - `ExecutorService` and cached thread pools for decoupled client connections.
   - `SwingUtilities.invokeLater()` to guarantee thread-safe GUI updates on the Event Dispatch Thread (EDT).
   - Thread-safe collections (`CopyOnWriteArrayList`, `ConcurrentLinkedQueue`).
   - Non-blocking socket workers preventing any UI freezing during heavy transfers.
3. **Object-Oriented Design & Clean Architecture**:
   - Clean layer separation: `netpulse.protocol`, `netpulse.model`, `netpulse.server`, `netpulse.client`, `netpulse.ui`, `netpulse.history`, `netpulse.util`.
   - Observer pattern with decoupled listener interfaces (`SpeedTestListener`, `ServerListener`).
4. **File Handling & Serialization**:
   - History persistence to CSV file with automatic parsing, serialization, and recovery.
   - Graphical report export to high-resolution PNG using `ImageIO` and `BufferedImage`.
5. **Exception Handling**:
   - Custom exceptions (`SpeedTestException`).
   - Comprehensive error recovery for `ConnectException`, `BindException`, `SocketTimeoutException`, and mid-stream disconnects.
6. **Custom Java 2D Graphics (`java.awt.*`)**:
   - Custom anti-aliased canvas components: `SpeedGauge`, `RealtimeGraph`, `StatBadge`, `ModernProgressBar`.
   - Double-buffered smooth graphics rendering without third-party heavy dependencies.

---

## 📁 Project Structure

```
NetPulse-LAN-Speed-Tester/
├── src/
│   └── netpulse/
│       ├── NetPulseApp.java              # Main Entry Point & Unified Suite Launcher
│       ├── client/
│       │   ├── ClientGUI.java            # Client Desktop Application
│       │   ├── SpeedTestClient.java      # Client Socket & Benchmark Engine
│       │   └── TestConfig.java           # Test Parameters (Host, Port, Size, Unit)
│       ├── server/
│       │   ├── ServerGUI.java            # Server Desktop Application
│       │   ├── SpeedTestServer.java      # Multi-Threaded TCP Socket Server
│       │   └── ClientHandler.java        # Per-Client Connection Handler
│       ├── protocol/
│       │   ├── ProtocolConstants.java    # Magic headers, opcodes, buffer sizes
│       │   ├── TestType.java             # PING, DOWNLOAD, UPLOAD, FULL
│       │   └── SpeedTestResult.java      # Completed Test Metrics & Sample Data
│       ├── model/
│       │   ├── SpeedSample.java          # Instantaneous speed & progress snapshot
│       │   └── HistoryRecord.java        # Serialized record for persistence
│       ├── history/
│       │   └── HistoryManager.java       # Disk persistence (CSV), export & filter
│       ├── ui/
│       │   ├── theme/
│       │   │   └── ModernTheme.java      # Dark-mode color palette & typography
│       │   ├── components/
│       │   │   ├── ModernButton.java     # Rounded hover-animated buttons
│       │   │   ├── ModernCard.java       # Dark elevated card containers
│       │   │   ├── SpeedGauge.java       # Circular radial speedometer
│       │   │   ├── RealtimeGraph.java    # Live dynamic 2D speed curve
│       │   │   ├── StatBadge.java        # Metric highlight cards
│       │   │   ├── ModernProgressBar.java# Gradient progress indicator
│       │   │   └── HistoryDialog.java    # Searchable history table dialog
│       │   └── util/
│       │       └── ReportExporter.java   # PNG Certificate & Text Report generator
│       ├── util/
│       │   ├── IconGenerator.java        # App logo & multi-res ICO generator
│       │   ├── NetworkUtils.java         # IPv4 interface & LAN discovery
│       │   ├── FormatUtils.java          # Speed, byte size, duration formatting
│       │   └── SpeedTestException.java   # Custom checked exception
│       └── test/
│           └── TestBenchmarkEngine.java  # Automated headless integration test
├── resources/
│   ├── icon.png                          # 512x512 High-Res Application Logo
│   └── icon.ico                          # Multi-Resolution Windows Icon (16-256px)
├── dist/
│   ├── NetPulse.jar                      # Runnable Fat JAR with embedded resources
│   └── bundle/NetPulse/
│       ├── NetPulse.exe                  # Standalone Windows Executable
│       ├── runtime/                      # Bundled minimal Java Runtime (jlink)
│       └── app/                          # Packaged application JAR
├── installer/
│   ├── Setup-NetPulse.bat                # 1-Click Windows Application Installer
│   ├── install.ps1                       # Installer script (Shortcuts, Registry, Start Menu)
│   └── NetPulse-Setup.iss                # Optional Inno Setup compilation script
├── scripts/
│   ├── run-suite.bat                     # Run Unified Launcher
│   ├── run-client.bat                    # Run Client Mode
│   ├── run-server.bat                    # Run Server Mode
│   ├── run-both.bat                      # Run Both (Single-PC Loopback Demo)
│   └── build-all.bat                     # Recompile, package JAR and EXE bundle
├── README.md                             # User Manual & Documentation
└── PROJECT_REPORT.md                     # Academic Report & Review Defense Guide
```

---

## 💻 How to Run the Application

### Option A: Using the Windows Installed Shortcuts (Recommended)
1. Run `installer\Setup-NetPulse.bat` (or use the existing Desktop shortcut **"NetPulse LAN Speed Tester"**).
2. The application will launch with the custom icon and native Windows look.

### Option B: Using the Included Quick Batch Scripts
- Double-click `scripts\run-suite.bat` to launch the **Unified Suite Launcher**.
- Double-click `scripts\run-both.bat` to launch **both Server and Client** simultaneously on the same machine.
- Double-click `scripts\run-server.bat` to launch only the **Server**.
- Double-click `scripts\run-client.bat` to launch only the **Client**.

### Option C: Using Command Line (JAR)
```cmd
# Launch the Suite Hub
java -jar dist\NetPulse.jar

# Launch Client directly
java -jar dist\NetPulse.jar --client

# Launch Server directly
java -jar dist\NetPulse.jar --server

# Launch Both directly (Loopback demo)
java -jar dist\NetPulse.jar --both
```

---

## 🌐 Demonstration Guide for Project Review

### Scenario 1: Demonstration on a Single Computer (Loopback Demo)
1. Click **"Launch Both"** on the Suite Hub (or run `scripts\run-both.bat`).
2. Two separate windows will open: **Server Window** on the left, **Client Window** on the right.
3. On the **Server Window**, click **"START SERVER"** (default port: `5201`).
4. On the **Client Window**:
   - Host: `127.0.0.1` (already filled by default).
   - Mode: Choose **"Full Benchmark"** (Ping + Download + Upload).
   - Payload Size: Choose `100 MB`.
   - Click **"START SPEED TEST"**.
5. Observe the live speedometer needle, the real-time bandwidth graph, live metric badges, and progress bar.
6. When complete, a summary dialog will appear. Click **"Export Report"** to generate a PNG certificate.
7. Click **"View History"** to inspect the persistent history table.

### Scenario 2: Demonstration on Two Computers over Local Area Network (LAN)
1. **On Computer 1 (Server Computer)**:
   - Run NetPulse and click **"Launch Server"**.
   - Note the detected LAN IPv4 address displayed in the IP Discovery Card (e.g., `192.168.1.50`).
   - Click **"START SERVER"**.
2. **On Computer 2 (Client Computer)**:
   - Run NetPulse and click **"Launch Client"**.
   - In the **Server IP / Hostname** field, type the IP of Computer 1 (e.g., `192.168.1.50`).
   - Port: `5201`.
   - Select data size (e.g., `100 MB` or `250 MB`).
   - Click **"START SPEED TEST"**.
3. The benchmark will run across the physical Wi-Fi or Ethernet cable, measuring actual LAN wire throughput, latency, and jitter!

---

## 📊 Speed Calculation Formulas

1. **Megabits per Second (Mbps)**:
   $$\text{Speed (Mbps)} = \frac{\text{Bytes Transferred} \times 8}{\text{Elapsed Time (seconds)} \times 10^6}$$
2. **Megabytes per Second (MB/s)**:
   $$\text{Speed (MB/s)} = \frac{\text{Speed (Mbps)}}{8}$$
3. **Network Jitter (ms)**:
   $$\text{Jitter} = \frac{1}{N - 1} \sum_{i=2}^{N} |\text{RTT}_i - \text{RTT}_{i-1}|$$

---

## 👨‍💻 Project Review Viva Q&A Cheat Sheet

- **Q: Why use TCP instead of UDP for this speed tester?**  
  *A: TCP provides reliable, ordered data transmission with window scaling. While UDP is used for raw packet loss testing, TCP measures real-world application throughput and reflects standard network transfer performance.*
- **Q: What is `TCP_NODELAY` and why did you enable it?**  
  *A: By default, TCP uses Nagle's algorithm, which buffers small outgoing packets to combine them. Setting `TCP_NODELAY = true` disables buffering, allowing immediate transmission of Ping request/response packets for accurate latency measurement.*
- **Q: Why don't you read/write files to disk during the speed test?**  
  *A: Writing or reading gigabytes of data to physical hard drives/SSDs introduces disk I/O bottlenecks. NetPulse uses pre-allocated memory buffers to benchmark the true network wire speed rather than storage drive speed.*
- **Q: How does the application prevent the GUI from freezing during transfer?**  
  *A: Socket operations run on background threads using an `ExecutorService`. The UI uses `SwingUtilities.invokeLater()` to update Swing components strictly on the Event Dispatch Thread (EDT).*

---
*NetPulse LAN Speed Tester v1.0.0 — Designed and Developed for Academic Review Submission.*
