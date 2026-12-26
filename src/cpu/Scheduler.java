package cpu;

import java.util.*;

public class Scheduler {
    public enum Policy {
        FCFS, SJF, SRTF, PRIORITY, RR
    }

    public static class Job {
        public final int arrival, burst, priority;

        public Job(int arrival, int burst, int priority) {
            if (arrival < 0 || burst < 1 || priority < 0 ||
                    arrival > 1000 || burst > 100 || priority > 99) {
                throw new IllegalArgumentException("Arrival 0–1000, burst 1–100, priority 0–99.");
            }
            this.arrival = arrival;
            this.burst = burst;
            this.priority = priority;
        }
    }

    public static class Slice {
        public final int id, start, end;

        Slice(int id, int start, int end) {
            this.id = id;
            this.start = start;
            this.end = end;
        }

        public String label() {
            return id < 0 ? "Idle" : "P" + (id + 1);
        }
    }

    public static class Result {
        public final List<Slice> timeline = new ArrayList<>();
        public final int[] finish, turnaround, waiting, response;

        Result(int n) {
            finish = new int[n];
            turnaround = new int[n];
            waiting = new int[n];
            response = new int[n];
            Arrays.fill(response, -1);
        }

        public double average(int[] values) {
            int sum = 0;
            for (int value : values) {
                sum += value;
            }
            return (double) sum / values.length;
        }
    }

    private static int rank(Policy policy, Job job, int remaining) {
        switch (policy) {
            case SJF: return job.burst;
            case SRTF: return remaining;
            case PRIORITY: return job.priority;
            default: return job.arrival;
        }
    }

    public static Result run(List<Job> jobs, Policy policy, int quantum) {
        int n = jobs.size();
        if (n < 1 || n > 20 || policy == null) {
            throw new IllegalArgumentException("Choose a policy and enter 1–20 processes.");
        }
        if (policy == Policy.RR && quantum < 1) {
            throw new IllegalArgumentException("Quantum must be positive.");
        }

        Result result = new Result(n);
        int[] left = new int[n];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            left[i] = jobs.get(i).burst;
            order.add(i);
        }
        order.sort(Comparator.comparingInt(i -> jobs.get(i).arrival));

        List<Integer> ready = new ArrayList<>();
        int time = 0;
        int next = 0;
        int previous = -1;
        while (next < n || !ready.isEmpty() || previous != -1) {
            while (next < n && jobs.get(order.get(next)).arrival <= time) {
                ready.add(order.get(next));
                next++;
            }
            // Arrivals at the quantum boundary enter before the outgoing job.
            if (previous != -1) {
                ready.add(previous);
                previous = -1;
            }
            if (ready.isEmpty()) {
                int arrival = jobs.get(order.get(next)).arrival;
                result.timeline.add(new Slice(-1, time, arrival));
                time = arrival;
                continue;
            }

            int best = 0;
            if (policy != Policy.RR) {
                for (int i = 1; i < ready.size(); i++) {
                    int a = ready.get(i);
                    int b = ready.get(best);
                    int ra = rank(policy, jobs.get(a), left[a]);
                    int rb = rank(policy, jobs.get(b), left[b]);
                    if (ra < rb || (ra == rb && order.indexOf(a) < order.indexOf(b))) {
                        best = i;
                    }
                }
            }
            int id = ready.remove(best);
            Job job = jobs.get(id);
            if (result.response[id] == -1) {
                result.response[id] = time - job.arrival;
            }

            int duration = left[id];
            if (policy == Policy.RR) {
                duration = Math.min(duration, quantum);
            }
            if (policy == Policy.SRTF && next < n) {
                duration = Math.min(duration, jobs.get(order.get(next)).arrival - time);
            }
            int start = time;
            time += duration;
            left[id] -= duration;

            List<Slice> slices = result.timeline;
            if (policy == Policy.SRTF && !slices.isEmpty() && slices.get(slices.size()-1).id == id) {
                start = slices.remove(slices.size()-1).start;
            }
            slices.add(new Slice(id, start, time));
            if (left[id] > 0) {
                previous = id;
            } else {
                result.finish[id] = time;
                result.turnaround[id] = time - job.arrival;
                result.waiting[id] = result.turnaround[id] - job.burst;
            }
        }
        return result;
    }
}
