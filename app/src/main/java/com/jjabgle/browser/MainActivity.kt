package com.google.browser

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var topWhiteBar: View

    private val prefs by lazy { getSharedPreferences("jjabgle_prefs", MODE_PRIVATE) }
    private val longPressHandler = Handler(Looper.getMainLooper())
    private var longPressTriggered = false

    private val urlDefault = "https://3jsbi110.github.io/1"
    private val urlTrigger = "https://3jsbi110.github.io/2"
    private val urlGoogle = "https://www.google.com"
    private val keyVisitedTwo = "visited_two"
    private val keyCameraRequested = "camera_requested_once"

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)
        hideSystemBars()

        webView = findViewById(R.id.webView)
        topWhiteBar = findViewById(R.id.topWhiteBar)

        setupWebView()
        setupTopBarLongPress()
        requestCameraPermissionIfFirstLaunch()

        val startUrl = if (prefs.getBoolean(keyVisitedTwo, false)) urlGoogle else urlDefault
        webView.loadUrl(startUrl)
    }

    private fun hideSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun requestCameraPermissionIfFirstLaunch() {
        val alreadyRequested = prefs.getBoolean(keyCameraRequested, false)
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (!alreadyRequested && !granted) {
            prefs.edit().putBoolean(keyCameraRequested, true).apply()
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest?) {
                request?.grant(request.resources)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val target = request?.url?.toString() ?: return false
                checkAndRecordTriggerUrl(target)
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                checkAndRecordTriggerUrl(url)
            }
        }
    }

    private fun checkAndRecordTriggerUrl(url: String?) {
        if (url == null) return
        val normalized = url.trimEnd('/')
        if (normalized == urlTrigger.trimEnd('/')) {
            prefs.edit().putBoolean(keyVisitedTwo, true).apply()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTopBarLongPress() {
        val longPressRunnable = Runnable {
            longPressTriggered = true
            val currentUrl = webView.url ?: ""
            Toast.makeText(this, currentUrl, Toast.LENGTH_LONG).show()
        }

        topWhiteBar.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    longPressTriggered = false
                    longPressHandler.postDelayed(longPressRunnable, 10_000L)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    longPressHandler.removeCallbacks(longPressRunnable)
                    longPressTriggered
                }
                else -> false
            }
        }
    }

    override fun onDestroy() {
        longPressHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
