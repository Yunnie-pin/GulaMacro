package id.gulamacro.data

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

internal fun File.writeTextAtomically(text: String) = writeAtomically(text.toByteArray())

// Write-then-rename so a crash or power loss never leaves a half-written file behind.
internal fun File.writeAtomically(bytes: ByteArray) {
    val temp = File(parentFile, "$name.tmp")
    FileOutputStream(temp).use { out ->
        out.write(bytes)
        out.fd.sync()
    }
    Files.move(temp.toPath(), toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
}
