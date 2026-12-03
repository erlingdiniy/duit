package com.diniy.duit.wear

import com.diniy.duit.wearprotocol.WearProtocol
import com.diniy.duit.wearprotocol.WearProtocol.QuickAdd
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlinx.coroutines.flow.first

class WearProtocolTest {
    private val id = "0123456789abcdef0123456789abcdef"

    @Test
    fun roundTripsAndCleansNote() {
        val q = WearProtocol.decode(WearProtocol.encode(QuickAdd(id, 1250, " Teh|tarik\n ")))
        assertEquals(QuickAdd(id, 1250, "Tehtarik"), q)
    }

    @Test
    fun rejectsMalformedOrOutOfRange() {
        fun raw(s: String) = WearProtocol.decode(s.toByteArray())
        assertNull(raw("v1|$id|0|x"))
        assertNull(raw("v1|$id|${WearProtocol.MAX_AMOUNT_SEN + 1}|x"))
        assertNull(raw("v1|$id|-5|x"))
        assertNull(raw("v1|NOTHEX|100|x"))
        assertNull(raw("v2|$id|100|x"))
        assertNull(raw("v1|$id|1.5|x"))
        assertNull(WearProtocol.decode(ByteArray(300) { 'a'.code.toByte() }))
        assertEquals(40, raw("v1|$id|100|" + "a".repeat(80))!!.note.length)
    }
}

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class WearReceiveTest {
    @Test
    fun quickAddLandsInInboxOnceAndInvalidIsIgnored() = kotlinx.coroutines.runBlocking {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(ctx, com.diniy.duit.data.local.DuitDatabase::class.java).allowMainThreadQueries().build()
        val dao = db.automationDao()
        val id = "fedcba9876543210fedcba9876543210"
        val bytes = WearProtocol.encode(QuickAdd(id, 1250, "Teh tarik"))
        org.junit.Assert.assertTrue(WearBridge.receiveQuickAdd(ctx, bytes, 1_000L, dao))
        org.junit.Assert.assertTrue(WearBridge.receiveQuickAdd(ctx, bytes, 2_000L, dao)) // replay: acknowledged, not duplicated
        org.junit.Assert.assertFalse(WearBridge.receiveQuickAdd(ctx, "v1|bad".toByteArray(), dao = dao))
        val pending = dao.observePending().first()
        db.close()
        assertEquals(1, pending.size)
        assertEquals(1250L, pending.single().amountSen)
        assertEquals("Teh tarik", pending.single().merchant)
        assertEquals(WearBridge.PROVIDER_KEY, pending.single().providerKey)
    }
}
