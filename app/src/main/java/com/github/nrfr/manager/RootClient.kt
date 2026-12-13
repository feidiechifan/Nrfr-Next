package com.github.nrfr.manager

import android.os.Process
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

private const val PREFIX = "NRFR:"

internal object RootClient {
    fun execute(apk: String, request: JSONObject): JSONObject {
        // Only the package manager's APK path goes through the shell. Data travels over stdin.
        val path = apk.replace("'", "'\\''")
        val command = "export CLASSPATH='$path'; exec /system/bin/app_process /system/bin com.github.nrfr.manager.RootMain"
        val process = try {
            ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        } catch (e: IOException) {
            throw IOException("无法启动 su，请在 Root 管理器中为本应用授权", e)
        }
        val output = FutureTask {
            process.inputStream.bufferedReader().useLines { lines ->
                lines.lastOrNull { it.startsWith(PREFIX) }?.removePrefix(PREFIX)
            }
        }
        thread(isDaemon = true, name = "Nrfr-response") { output.run() }
        try {
            process.outputStream.bufferedWriter().use { it.write(request.toString()); it.newLine() }
            check(process.waitFor(45, TimeUnit.SECONDS)) { "Root 操作超时，请重新读取确认配置" }
            val response = output.get(2, TimeUnit.SECONDS)
            check(process.exitValue() == 0 && response != null) {
                "未收到 Root 响应，请检查 su 授权"
            }
            val result = JSONObject(response)
            check(!result.has("error")) { result.getString("error") }
            return result
        } finally {
            process.destroy()
            output.cancel(true)
        }
    }
}

// One request per process. No exported Android components or persistent root shell.
object RootMain {
    @JvmStatic
    fun main(args: Array<String>) {
        val response = try {
            check(Process.myUid() == 0) { "su 未授予 UID 0" }
            val request = JSONObject(System.`in`.bufferedReader().readLine())
            CarrierOperations.execute(request) { it }
        } catch (e: Throwable) {
            JSONObject().put("error", "${e.javaClass.simpleName}: ${e.message}")
        }
        println(PREFIX + response)
        System.out.flush()
    }
}
