package com.mlmvpn.scanner.method

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Snapshot(
    val phase: String = "IDLE",
    val percent: Int = 0,
    val detail: String = "",
    val outer: String = "",
    val region: String = "",
    val steps: List<Pair<String, String>> = emptyList(),
) {
    val active get() = phase != "IDLE" && phase != "FAILED"
}

/** A method service lives in its own process; it hands its state and log to the app through these files. */
open class MethodState(private val folder: String, private val label: String) {
    private fun dir(c: Context) = File(c.filesDir, folder).apply { mkdirs() }
    fun statusFile(c: Context) = File(dir(c), "status.json")
    fun logFile(c: Context) = File(dir(c), "log.txt")

    fun write(c: Context, s: Snapshot) {
        runCatching {
            val steps = JSONArray()
            s.steps.forEach { steps.put(JSONArray().put(it.first).put(it.second)) }
            val json = JSONObject().put("phase", s.phase).put("percent", s.percent).put("detail", s.detail)
                .put("outer", s.outer).put("region", s.region).put("steps", steps)
            val tmp = File(dir(c), "status.tmp")
            tmp.writeText(json.toString())
            tmp.renameTo(statusFile(c))
        }
    }

    fun read(c: Context): Snapshot = runCatching {
        val f = statusFile(c)
        val o = JSONObject(f.readText())
        val steps = o.getJSONArray("steps")
        val s = Snapshot(
            o.getString("phase"), o.getInt("percent"), o.getString("detail"), o.getString("outer"), o.getString("region"),
            (0 until steps.length()).map { steps.getJSONArray(it).getString(0) to steps.getJSONArray(it).getString(1) },
        )
        // The service rewrites the file every second; an old "active" one means its process died.
        if (s.active && System.currentTimeMillis() - f.lastModified() > 15_000)
            s.copy(phase = "FAILED", detail = "پردازهٔ $label ناگهان بسته شد؛ لاگ را ببینید")
        else s
    }.getOrDefault(Snapshot())
}

object PowState : MethodState("scd_pow", "PoW")
object FoxyState : MethodState("scd_foxy", "Foxy")
