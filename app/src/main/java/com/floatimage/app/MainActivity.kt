package com.floatimage.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : Activity() {
    private var selectedPath: String? = null
    private var alpha = 1f
    private val pickImage = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 36, 28, 24)
        }
        root.addView(TextView(this).apply {
            text = "浮图 GIF"
            textSize = 26f
        })
        root.addView(TextView(this).apply {
            text = "选择图片或 GIF，开启悬浮窗后可在其他应用上方显示。"
            textSize = 15f
            setPadding(0, 18, 0, 24)
        })
        root.addView(Button(this).apply {
            text = "选择图片 / GIF"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "image/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }
                startActivityForResult(intent, pickImage)
            }
        })
        root.addView(TextView(this).apply { text = "透明度"; setPadding(0, 18, 0, 4) })
        root.addView(SeekBar(this).apply {
            max = 100
            progress = 100
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    alpha = (progress.coerceAtLeast(15) / 100f)
                    sendAlpha()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
        root.addView(Button(this).apply {
            text = "开启悬浮显示"
            setOnClickListener { startFloating() }
        })
        root.addView(Button(this).apply {
            text = "关闭悬浮显示"
            setOnClickListener { stopService(Intent(this@MainActivity, FloatService::class.java)) }
        })
        setContentView(root)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickImage && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.openInputStream(uri)?.use { input ->
                    val file = File(cacheDir, "floating_image")
                    file.outputStream().use { output -> input.copyTo(output) }
                    selectedPath = file.absolutePath
                    Toast.makeText(this, "已选择图片", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(this, "读取图片失败", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startFloating() {
        val path = selectedPath
        if (path == null) {
            Toast.makeText(this, "请先选择图片或 GIF", Toast.LENGTH_SHORT).show()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "请允许“显示在其他应用上层”，然后返回并再次点击开启", Toast.LENGTH_LONG).show()
            return
        }
        val intent = Intent(this, FloatService::class.java).putExtra(FloatService.EXTRA_PATH, path).putExtra(FloatService.EXTRA_ALPHA, alpha)
        ContextCompat.startForegroundService(this, intent)
    }

    private fun sendAlpha() {
        if (selectedPath != null) {
            sendBroadcast(Intent(FloatService.ACTION_ALPHA).setPackage(packageName).putExtra(FloatService.EXTRA_ALPHA, alpha))
        }
    }
}
