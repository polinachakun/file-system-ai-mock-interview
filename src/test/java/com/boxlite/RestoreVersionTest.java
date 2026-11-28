package com.boxlite;

import static com.boxlite.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import com.boxlite.Errors.ConflictException;
import com.boxlite.Errors.NotFoundException;
import com.boxlite.Errors.PermissionDeniedException;
import com.boxlite.Errors.QuotaExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestoreVersionTest {
    StorageService svc;
    long aliceRoot;

    @BeforeEach
    void setUp() {
        svc = newService();
        aliceRoot = svc.rootOf("alice");
    }

    @Test
    void restoreCreatesNewVersionWithOldContent() {
        long fid = svc.upload("alice", aliceRoot, "a.txt", bytes("v1"));
        svc.uploadNewVersion("alice", fid, bytes("v2"));

        assertEquals(3, svc.restoreVersion("alice", fid, 1));
        assertArrayEquals(bytes("v1"), svc.download("alice", fid));
        assertArrayEquals(bytes("v2"), svc.download("alice", fid, 2));
        assertEquals(6, svc.getUser("alice").getUsedBytes());
    }

    @Test
    void unknownVersionNotFound() {
        long fid = svc.upload("alice", aliceRoot, "a.txt", bytes("v1"));
        assertThrows(NotFoundException.class, () -> svc.restoreVersion("alice", fid, 7));
    }

    @Test
    void viewerDenied() {
        long fid = svc.upload("alice", aliceRoot, "a.txt", bytes("v1"));
        svc.share("alice", fid, "bob", Role.VIEWER);
        // Permission is checked before the version lookup, so even a bogus version is denied.
        assertThrows(PermissionDeniedException.class, () -> svc.restoreVersion("bob", fid, 1));
        assertThrows(PermissionDeniedException.class, () -> svc.restoreVersion("bob", fid, 99));
    }

    @Test
    void quotaExceeded() {
        long fid = svc.upload("alice", aliceRoot, "a.bin", ofSize(60));
        assertThrows(QuotaExceededException.class, () -> svc.restoreVersion("alice", fid, 1));
        assertEquals(60, svc.getUser("alice").getUsedBytes());
        assertThrows(NotFoundException.class, () -> svc.download("alice", fid, 2));
    }

    @Test
    void folderIdConflict() {
        long folder = svc.createFolder("alice", aliceRoot, "docs");
        assertThrows(ConflictException.class, () -> svc.restoreVersion("alice", folder, 1));
    }

    @Test
    void editorCanRestoreAndOwnerIsCharged() {
        long shared = svc.createFolder("alice", aliceRoot, "shared");
        long fid = svc.upload("alice", shared, "a.txt", bytes("v1"));
        svc.share("alice", shared, "bob", Role.EDITOR);

        assertEquals(2, svc.restoreVersion("bob", fid, 1));
        assertEquals(4, svc.getUser("alice").getUsedBytes());
        assertEquals(0, svc.getUser("bob").getUsedBytes());
    }

    @Test
    void restoredVersionDoesNotShareBytesWithOriginal() {
        long fid = svc.upload("alice", aliceRoot, "a.txt", bytes("v1"));
        svc.uploadNewVersion("alice", fid, bytes("v2"));
        svc.restoreVersion("alice", fid, 1);

        svc.download("alice", fid)[0] = 'X';   // mutate what a caller got back
        assertArrayEquals(bytes("v1"), svc.download("alice", fid, 1));
        assertArrayEquals(bytes("v1"), svc.download("alice", fid, 3));
    }
}
