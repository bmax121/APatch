package me.bmax.apatch.util

import com.topjohnwu.superuser.CallbackList
import java.util.concurrent.Executor

/** Deliver lines on libsu's output reader so exec waits for their callbacks to complete. */
internal fun streamShellOutput(onLine: (String) -> Unit): CallbackList<String> =
    object : CallbackList<String>(Executor { it.run() }) {
        override fun onAddElement(line: String) = onLine(line)
    }
