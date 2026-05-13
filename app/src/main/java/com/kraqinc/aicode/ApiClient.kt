package com.kraqinc.aicode

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GeneratedProject(
    val projectName: String,
    val summary: String,
    val files: Map<String, String>
)

object ApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    fun generate(prompt: String, projectName: String, stack: String): GeneratedProject {
        val body = JSONObject()
            .put("prompt", prompt)
            .put("projectName", projectName)
            .put("stack", stack)
            .toString()
            .toRequestBody(jsonType)

        val request = Request.Builder()
            .url("${BuildConfig.BACKEND_BASE_URL}/api/generate")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Backend error: ${response.code}")
            }
            val raw = response.body?.string().orEmpty()
            val json = JSONObject(raw)
            val filesJson = json.getJSONObject("files")
            val files = buildMap<String, String> {
                val keys = filesJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, filesJson.getString(key))
                }
            }
            return GeneratedProject(
                projectName = json.getString("projectName"),
                summary = json.optString("summary", ""),
                files = files
            )
        }
    }
}
