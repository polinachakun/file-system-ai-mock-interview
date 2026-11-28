package com.boxlite;

import static com.boxlite.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeleteQuotaTest {
    StorageService svc;
    long aliceRoot;

    @BeforeEach
    void setUp() {
        svc = newService();
        aliceRoot = svc.rootOf("alice");
    }

    @Test
    void deletingFileRefundsAllVersions() {
        long fid = svc.upload("alice", aliceRoot, "a.bin", ofSize(30));
        svc.uploadNewVersion("alice", fid, ofSize(20));
        svc.delete("alice", fid);
        assertEquals(0, svc.getUser("alice").getUsedBytes());
    }

    @Test
    void deletingFolderRefundsEverythingInside() {
        long docs = svc.createFolder("alice", aliceRoot, "docs");
        long sub = svc.createFolder("alice", docs, "sub");
        long a = svc.upload("alice", docs, "a.bin", ofSize(10));
        svc.uploadNewVersion("alice", a, ofSize(20));
        svc.upload("alice", sub, "b.bin", ofSize(5));

        svc.delete("alice", docs);
        assertEquals(0, svc.getUser("alice").getUsedBytes());
    }

    @Test
    void editorDeletingRefundsOwner() {
        long shared = svc.createFolder("alice", aliceRoot, "shared");
        svc.share("alice", shared, "bob", Role.EDITOR);
        long fid = svc.upload("bob", shared, "from_bob.bin", ofSize(10));

        svc.delete("bob", fid);
        assertEquals(0, svc.getUser("alice").getUsedBytes());
    }
}
