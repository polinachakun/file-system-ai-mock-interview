package com.boxlite;
import org.junit.jupiter.api.Test;
class SearchBenchmarkTest {
    @Test
    void searchSpeed() {
        StorageService svc = new StorageService();
        int users = 2000, filesPerUser = 50;
        for (int u = 0; u < users; u++) {
            String id = "user" + u;
            svc.createUser(id, 1_000_000);
            long root = svc.rootOf(id);
            for (int f = 0; f < filesPerUser; f++) {
                svc.upload(id, root, "report-" + f + ".txt", new byte[1]);
            }
        }
        svc.search("user0", "report");                       // warm-up
        long start = System.nanoTime();
        for (int i = 0; i < 100; i++) svc.search("user0", "report");
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.println("items=" + (users * filesPerUser) + ", 100 searches: " + ms + " ms");
    }
}
