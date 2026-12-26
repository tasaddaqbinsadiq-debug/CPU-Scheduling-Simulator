# CPU Scheduling Simulator

Compare five single-core scheduling policies on the same workload. Edit the processes once, run all five policies, then select a row to see which process ran when and how long each one waited.

**Java 21 · Swing · Eclipse · No external dependencies**

![Simulator showing the four-process example and shortest remaining time schedule](docs/simulator.png)

## Run in Eclipse

1. Install a JDK 21 and select it under **Preferences → Java → Installed JREs**.
2. [Download the project ZIP](https://github.com/tasaddaqbinsadiq-debug/CPU-Scheduling-Simulator/archive/refs/heads/main.zip).
3. Open **File → Import → General → Existing Projects into Workspace**. Choose **Select archive file**, browse to the ZIP, select **CPU-Scheduling-Simulator** and click **Finish**.
4. Open **src → cpu → Main.java** and choose **Run As → Java Application**.

If you already cloned the repository, choose **Select root directory** in step 3 and select the cloned folder.

## Try the example

The app starts with four processes and a Round Robin quantum of 2. Select **SRTF** and follow P1. It starts at time 0, pauses at time 2 when the shorter P2 arrives, and resumes at time 11. It finishes at 16 after using 7 CPU units, so its total wait is 9.

| Policy | Selection rule | Mean wait | Mean turnaround | Mean response |
| --- | --- | ---: | ---: | ---: |
| FCFS | First come, first served | 4.75 | 8.75 | 4.75 |
| SJF | Shortest available job, non-preemptive | 4.00 | 8.00 | 4.00 |
| SRTF | Shortest remaining time, reconsidered on arrival | 3.00 | 7.00 | 0.50 |
| Priority | Lowest priority number first, non-preemptive | 5.50 | 9.50 | 5.50 |
| RR | Round Robin with a FIFO ready queue | 5.00 | 9.00 | 1.50 |

Change **RR quantum** to 1 and click **Run all**. Compare RR with the original results. The other four policies ignore the quantum. **Example** restores the starting data.

## Enter your own workload

- Use **+ Add** or select a row and click **Remove**. Run with 1–20 processes.
- Double-click a numeric cell. Use whole numbers for arrival (0–1000), burst (1–100), priority (0–99) and quantum (at least 1).
- Click **Run all** and select a policy. Read exact start and end times from each block. Widths are adjusted for readability. Scroll horizontally for long schedules.

The model assumes one CPU burst per process, no I/O and zero context-switch cost. Ties favor earlier arrivals, then input order. In RR, arrivals at the slice boundary join the queue before the outgoing process. Gray blocks show idle time.

## Metrics

| Metric | Calculation |
| --- | --- |
| Turnaround | Finish − arrival |
| Waiting | Turnaround − burst |
| Response | First start − arrival |
| CPU utilization | Total burst time ÷ final finish time × 100, measured from time zero |

## Build and test from the terminal

From the project root with JDK 21 on your PATH, run the following commands. The last command opens the desktop window.

```sh
javac -encoding UTF-8 -d bin src/cpu/Scheduler.java src/cpu/Main.java src/cpu/SchedulerTest.java
java -cp bin cpu.SchedulerTest
java -cp bin cpu.Main
```

[Scheduler.java](src/cpu/Scheduler.java) contains the simulation engine. [Main.java](src/cpu/Main.java) handles Swing and user input. [SchedulerTest.java](src/cpu/SchedulerTest.java) checks 17 schedules and four invalid inputs without a testing framework. Run it as a Java application in Eclipse to see the result in the Console.
