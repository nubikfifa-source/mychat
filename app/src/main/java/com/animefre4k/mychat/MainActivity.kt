package com.animefre4k.mychat

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.Base64
import android.webkit.*
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#17212B")
        window.navigationBarColor = Color.parseColor("#17212B")

        val perms = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        if (perms.any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }) {
            ActivityCompat.requestPermissions(this, perms.toTypedArray(), 100)
        }

        val svc = Intent(this, ChatPushService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(WebView(this@MainActivity), true)
        }

        webView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#0E1621"))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                allowUniversalAccessFromFileURLs = true
                mediaPlaybackRequiresUserGesture = false
            }
            setDownloadListener { url, _, _, _, _ ->
                if (url.startsWith("data:")) {
                    try {
                        val b64 = url.substringAfter(",")
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                        val file = File(dir, "mychat_backup_${System.currentTimeMillis() / 1000}.json")
                        file.writeBytes(bytes)
                        Toast.makeText(this@MainActivity, "Бэкап сохранён в Загрузки:\n${file.name}", Toast.LENGTH_LONG).show()
                    } catch (e: Throwable) {
                        Toast.makeText(this@MainActivity, "Ошибка сохранения: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onPermissionRequest(request: PermissionRequest) { request.grant(request.resources) }
                override fun onShowFileChooser(vw: WebView?, cb: ValueCallback<Array<Uri>>?, p: FileChooserParams?): Boolean {
                    fileCallback?.onReceiveValue(null); fileCallback = cb
                    val i = Intent(Intent.ACTION_GET_CONTENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "*/*" }
                    startActivityForResult(Intent.createChooser(i, "Выбор файла"), 200)
                    return true
                }
            }
            webViewClient = WebViewClient()
        }

        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    override fun onResume() { super.onResume(); ChatPushService.isAppForeground = true }
    override fun onPause() { super.onPause(); ChatPushService.isAppForeground = false }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == 200) {
            fileCallback?.onReceiveValue(if (res == Activity.RESULT_OK && data?.data != null) arrayOf(data.data!!) else null)
            fileCallback = null
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (webView.canGoBack()) webView.goBack() else super.onBackPressed() }
}
