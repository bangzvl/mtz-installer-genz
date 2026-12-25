package com.android.thememanager

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import java.util.zip.ZipFile

/** Menampilkan apa yang diterima dari Temaku, supaya skrip uji bisa memeriksanya. */
class ApplyThemeForScreenshot : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra("theme_file_path").orEmpty()
        val count = runCatching { ZipFile(path).use { it.size() } }.getOrElse { -1 }
        setContentView(TextView(this).apply { text = "TIRUAN isi=$count dari=${intent.getStringExtra("api_called_from")} file=$path"; textSize = 18f; setPadding(40, 200, 40, 40) })
    }
}
