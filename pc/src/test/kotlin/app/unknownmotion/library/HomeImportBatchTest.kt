package app.unknownmotion.library

import android.content.Desk
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeImportBatchTest {
    @Test fun formatsSingleCompleteAndPartialBatches() {
        val batch = HomeImportBatch(assets = false, Desk.context)
        val opening = Uri.parse("file:///Opening.xml")
        batch.success(opening)
        assertEquals(listOf("Imported Opening.xml"), batch.messages().map { it.resolve() })

        repeat(3) { batch.success(opening) }
        assertEquals(listOf("4 imported"), batch.messages().map { it.resolve() })

        val missing = Uri.parse("file:///missing.umproj")
        batch.failure(missing, "Missing media")
        assertEquals(listOf("4 of 5 imported", "missing.umproj: Missing media"), batch.messages().map { it.resolve() })

        val failed = HomeImportBatch(assets = true, Desk.context)
        failed.failure(missing, "Missing media")
        assertEquals(listOf("missing.umproj: Missing media"), failed.messages().map { it.resolve() })
    }
}
