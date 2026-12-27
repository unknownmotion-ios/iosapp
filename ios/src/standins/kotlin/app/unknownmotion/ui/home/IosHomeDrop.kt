package app.unknownmotion.ui.home

import androidx.compose.ui.Modifier
import app.unknownmotion.platform.Uri

internal fun homeFileDropTarget(enabled: Boolean, onHover: (Boolean) -> Unit, onFiles: suspend (List<Uri>) -> Unit): Modifier = Modifier
