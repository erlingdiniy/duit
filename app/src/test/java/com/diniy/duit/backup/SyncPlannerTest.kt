package com.diniy.duit.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Robolectric only for org.json in the envelope tests.
@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class SyncPlannerTest {
    private fun meta(gen: Long, fp: String) = SyncMeta(gen, "other", "Phone B", 1L, fp)

    @Test fun noFileYetPushesFirstVersion() =
        assertEquals(SyncDecision.Push(1, null), SyncPlanner.decide("a", LocalSyncState(0, null), null))

    @Test fun identicalDataIsAdoptedNotOverwritten() =
        assertEquals(SyncDecision.UpToDate(meta(4, "a")), SyncPlanner.decide("a", LocalSyncState(0, null), meta(4, "a")))

    @Test fun nothingChanged() =
        assertEquals(SyncDecision.UpToDate(null), SyncPlanner.decide("a", LocalSyncState(2, "a", "r"), meta(2, "r")))

    @Test fun onlyLocalChangedPushesNextGeneration() =
        assertEquals(SyncDecision.Push(3, 2), SyncPlanner.decide("b", LocalSyncState(2, "a", "a"), meta(2, "a")))

    @Test fun onlyRemoteChangedPulls() =
        assertEquals(SyncDecision.Pull(meta(3, "c")), SyncPlanner.decide("a", LocalSyncState(2, "a", "a"), meta(3, "c")))

    @Test fun bothChangedIsConflict() =
        assertEquals(SyncDecision.Conflict(meta(3, "c"), firstJoin = false), SyncPlanner.decide("b", LocalSyncState(2, "a", "a"), meta(3, "c")))

    @Test fun firstJoinWithDifferentDataAsksUser() =
        assertEquals(SyncDecision.Conflict(meta(5, "c"), firstJoin = true), SyncPlanner.decide("b", LocalSyncState(0, null), meta(5, "c")))

    @Test fun olderFileIsRefused() =
        assertTrue(SyncPlanner.decide("a", LocalSyncState(6, "a", "a"), meta(5, "z")) is SyncDecision.Rollback)

    @Test fun sameGenerationDifferentContentIsARace() =
        assertEquals(SyncDecision.Conflict(meta(2, "x"), firstJoin = false), SyncPlanner.decide("a", LocalSyncState(2, "a", "r"), meta(2, "x")))

    /** After a pull the local fingerprint may differ from the file's; with neither side changed that is up to date. */
    @Test fun restoredFingerprintDriftIsNotAConflict() =
        assertEquals(SyncDecision.UpToDate(null), SyncPlanner.decide("local", LocalSyncState(3, "local", "remote"), meta(3, "remote")))

    @Test fun envelopeRoundTrip() {
        val m = SyncMeta(7, "id", "Phone \"A\"", 42, "fp")
        val (back, payload) = SyncEnvelope.unwrap(SyncEnvelope.wrap(m, "{\"x\":1}"))
        assertEquals(m, back)
        assertEquals("{\"x\":1}", payload)
    }

    @Test(expected = BackupFormatException::class)
    fun envelopeRejectsPlainBackup() {
        SyncEnvelope.unwrap("{\"dbSchemaVersion\":18}")
    }
}
