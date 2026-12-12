package `in`.nijatva.recorder.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * One recording on disk. The file is the recording; the JSON list only remembers the name and
 * the moment, so losing the list loses the labels and never the audio.
 */
data class Recording(
    val id: Long,
    val file: String,
    val at: Long,
    val seconds: Int,
) {
    fun label(): String = "%d:%02d".format(seconds / 60, seconds % 60)
}

object Recordings {

    private const val FILE = "recordings"
    private const val KEY = "list"

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun dir(context: Context): File = File(context.filesDir, "recordings").apply { mkdirs() }

    fun load(context: Context): List<Recording> {
        val raw = prefs(context).getString(KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    val file = o.optString("file", "")
                    // A recording whose file has gone is not a recording.
                    if (file.isNotEmpty() && File(dir(context), file).exists()) {
                        add(
                            Recording(
                                id = o.getLong("id"),
                                file = file,
                                at = o.optLong("at", 0L),
                                seconds = o.optInt("seconds", 0),
                            )
                        )
                    }
                }
            }.sortedByDescending { it.at }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save(context: Context, list: List<Recording>) {
        val array = JSONArray()
        list.forEach { r ->
            array.put(JSONObject().put("id", r.id).put("file", r.file).put("at", r.at).put("seconds", r.seconds))
        }
        prefs(context).edit().putString(KEY, array.toString()).apply()
    }

    fun add(context: Context, recording: Recording) = save(context, load(context) + recording)

    fun remove(context: Context, recording: Recording) {
        File(dir(context), recording.file).delete()
        save(context, load(context).filterNot { it.id == recording.id })
    }
}
