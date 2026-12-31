package app.funput.funput.ime.speech.tinyasr

/** JNI surface of the TinyASR offline recognizer in libfunput_jni. */
internal object TinyAsrNative {
    init {
        System.loadLibrary("funput_jni")
    }

    external fun nativeLoad(asrPath: String, vadPath: String): Boolean
    external fun nativeSessionNew(lang: String): Long
    external fun nativePush(handle: Long, pcm16: ByteArray): String
    external fun nativeFinish(handle: Long): String
    external fun nativeFree(handle: Long)
}

/**
 * Accumulates TinyASR events (one per line: P partial, C commit append,
 * R replace all) into the text shown in the field.
 */
internal class TinyAsrTranscript {
    private var committed = ""
    private var partial = ""

    val text: String
        get() = join(committed, partial)

    fun apply(encoded: String): String {
        for (line in encoded.lineSequence()) {
            if (line.length < 2 || line[1] != '\t') continue
            val value = line.substring(2)
            when (line[0]) {
                'P' -> partial = value
                'C' -> {
                    committed = join(committed, value)
                    partial = ""
                }
                'R' -> {
                    committed = value
                    partial = ""
                }
            }
        }
        return text
    }

    private fun join(left: String, right: String): String = when {
        left.isEmpty() -> right
        right.isEmpty() -> left
        else -> "$left $right"
    }
}
