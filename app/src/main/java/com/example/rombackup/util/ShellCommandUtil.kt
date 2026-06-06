package com.example.rombackup.util

import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.InputStreamReader

object ShellCommandUtil {

    fun executeRootCommand(command: String): String {
        return try {
            val process = Runtime.getRuntime().exec("su")
            val outputStream = DataOutputStream(process.outputStream)
            
            outputStream.writeBytes("$command\n")
            outputStream.writeBytes("exit\n")
            outputStream.flush()
            outputStream.close()

            val output = process.inputStream.bufferedReader().readText()
            val error = process.errorStream.bufferedReader().readText()
            
            process.waitFor()

            if (output.isNotBlank()) {
                output.trim()
            } else if (error.isNotBlank()) {
                "Error: " + error.trim()
            } else {
                ""
            }
        } catch (e: Exception) {
            "Exception: ${e.message}"
        }
    }
}
