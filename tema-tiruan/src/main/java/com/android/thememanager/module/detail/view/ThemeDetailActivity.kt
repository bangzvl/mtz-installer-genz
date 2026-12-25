package com.android.thememanager.module.detail.view

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Membaca tema dari koleksinya sendiri dan memeriksa setiap bagian, seperti yang dilakukan aplikasi Tema. */
class ThemeDetailActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val result = runCatching {
            val root = File(getExternalFilesDir(null), "MIUI/theme/.data")
            val id = intent.data!!.fragment!!
            val meta = JSONObject(File(root, "meta/theme/$id.mrm").readText())
            val subs = meta.getJSONArray("subResources")
            val codes = (0 until subs.length()).map { i ->
                val s = subs.getJSONObject(i)
                val code = s.getString("resourceCode")
                val part = JSONObject(File(root, "meta/$code/${s.getString("localId")}.mrm").readText())
                val bytes = File(root, "content/$code/${s.getString("localId")}.mrc").readBytes()
                val sum = MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }
                check(sum == part.getString("hash")) { "hash $code berbeda" }
                code
            }
            "KOLEKSI ${meta.getJSONObject("titles").getString("fallback")}: ${codes.sorted().joinToString(",")}"
        }.getOrElse { "KOLEKSI GAGAL $it" }
        setContentView(TextView(this).apply { text = result; textSize = 18f; setPadding(40, 200, 40, 40) })
    }
}
