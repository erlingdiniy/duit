package com.diniy.duit.sharedspace

import android.graphics.Bitmap
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QrCodesTest {
    @Test fun realInviteSurvivesQrRoundTrip() {
        repeat(25) { roundTrip() } // keys are random, so payload length and QR version vary
    }

    private fun roundTrip() {
        val admin = SpaceCrypto.newIdentity()
        val text = SignedInvite.create(Invite("spaceId123", "Rumah Kita", "adminId", admin.public.encoded, 1_900_000_000_000, "nonce1"), admin.private).qrText()
        val file = File.createTempFile("invite-qr", ".png")
        try {
            file.outputStream().use { QrCodes.encode(text, 720).compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertEquals(text, QrCodes.decode(file))
        } finally { file.delete() }
    }
}
