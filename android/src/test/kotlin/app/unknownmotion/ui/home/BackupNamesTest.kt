package app.unknownmotion.ui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupNamesTest {
    @Test fun onlyTheAppsOwnWeeklyBackupsMayBeReplaced() {
        assertTrue(isWeeklyBackupName("UnknownMotion-weekly-2026-10-22-1030.umbackup"))
        assertTrue(isWeeklyBackupName("UnknownMotion-weekly-2026-10-22-1030 (1).umbackup"))
        assertFalse(isWeeklyBackupName("UnknownMotion-weekly-2026-10-22-1030.umbackup copy.zip"))
        assertFalse(isWeeklyBackupName("UnknownMotion-backup-2026-10-22-1030.umbackup"))
        assertFalse(isWeeklyBackupName("UnknownMotion 20261022_101010.mp4"))
        assertFalse(isWeeklyBackupName("holiday.mp4"))
        assertFalse(isWeeklyBackupName(""))
        assertFalse(isWeeklyBackupName(null))
    }
}
