package javax.swing

object SwingUtilities {
    fun invokeLater(block: () -> Unit) = app.unknownmotion.ios.Main.post(block)
    fun isEventDispatchThread(): Boolean = app.unknownmotion.ios.Main.isMain
}
