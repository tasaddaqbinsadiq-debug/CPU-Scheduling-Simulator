package cpu;

import java.util.*;
import cpu.Scheduler.*;

public class SchedulerTest {
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void test(List<Job> jobs, Policy policy, int q, int... expected) {
        Result r = Scheduler.run(jobs, policy, q);
        check(Arrays.equals(r.finish, expected), policy + " finish " + Arrays.toString(r.finish));
        int[] used = new int[jobs.size()];
        int time = 0;
        for (Slice s : r.timeline) {
            check(s.start == time && s.end > time, "Timeline gap");
            time = s.end;
            if (s.id < 0) {
                continue;
            }
            Job job = jobs.get(s.id);
            check(s.start >= job.arrival, "Early start");
            if (used[s.id] == 0) {
                check(r.response[s.id] == s.start - job.arrival, "Response");
            }
            used[s.id] += s.end - s.start;
            check(policy != Policy.RR || s.end - s.start <= q, "Quantum");
        }
        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);
            check(used[i] == job.burst, "Burst");
            check(r.turnaround[i] == expected[i] - job.arrival, "Turnaround");
            check(r.waiting[i] == r.turnaround[i] - job.burst, "Wait");
        }
    }

    private static void reject(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Invalid input accepted");
        } catch (IllegalArgumentException expected) {
            return;
        }
    }

    public static void main(String[] args) {
        List<Job> sample = Arrays.asList(new Job(0, 7, 2), new Job(2, 4, 1),
                new Job(4, 1, 3), new Job(5, 4, 2));
        test(sample, Policy.FCFS, 2, 7, 11, 12, 16);
        test(sample, Policy.SJF, 2, 7, 12, 8, 16);
        test(sample, Policy.SRTF, 2, 16, 7, 5, 11);
        test(sample, Policy.PRIORITY, 2, 7, 11, 16, 15);
        test(sample, Policy.RR, 2, 16, 9, 7, 15);
        for (Policy p : Policy.values()) {
            test(Arrays.asList(new Job(9, 2, 1), new Job(2, 1, 1)), p, 2, 11, 3);
            test(Arrays.asList(new Job(0, 1, 1), new Job(0, 1, 1)), p, 2, 1, 2);
        }
        test(Arrays.asList(new Job(0, 4, 1), new Job(2, 1, 1)), Policy.RR, 2, 5, 3);
        test(Arrays.asList(new Job(0, 4, 1), new Job(2, 2, 1)), Policy.SRTF, 2, 4, 6);
        reject(() -> new Job(-1, 1, 0));
        reject(() -> new Job(1, 0, 0));
        reject(() -> Scheduler.run(sample, Policy.RR, 0));
        reject(() -> Scheduler.run(Collections.emptyList(), Policy.FCFS, 1));
        System.out.println("17 schedules and 4 validation checks passed.");
    }
}
