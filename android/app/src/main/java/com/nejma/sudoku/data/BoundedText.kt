package com.nejma.sudoku.data

import java.io.InputStream

/** Largest import or backup file accepted (characters). Guards against out-of-memory crashes. */
const val MAX_TEXT_FILE_CHARS = 5 * 1024 * 1024

/** Backups hold every saved game, so they are allowed to be larger than imports. */
const val MAX_BACKUP_CHARS = 32 * 1024 * 1024

/** Longest note that can be attached to one puzzle. */
const val MAX_NOTE_CHARS = 2000

/** Reads UTF-8 text, failing instead of loading an oversized file into memory. */
fun InputStream.readTextBounded(maxChars: Int = MAX_TEXT_FILE_CHARS): String {
    val reader = bufferedReader(Charsets.UTF_8)
    val out = StringBuilder()
    val buffer = CharArray(8192)
    while (true) {
        val n = reader.read(buffer)
        if (n < 0) break
        require(out.length + n <= maxChars) { "File is too large." }
        out.append(buffer, 0, n)
    }
    return out.toString()
}
