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
        val admin = SpaceCrypto.newIdentity()
        val text = Invite("spaceId123", "Rumah Kita", 2, SpaceCrypto.newSpaceKey(), "adminId", admin.public.encoded, 1_900_000_000_000).encode()
        val file = File.createTempFile("invite-qr", ".png")
        try {
            file.outputStream().use { QrCodes.encode(text, 720).compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertEquals(text, QrCodes.decode(file))
        } finally { file.delete() }
    }
}
