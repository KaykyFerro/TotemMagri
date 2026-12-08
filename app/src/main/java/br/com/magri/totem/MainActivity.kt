package br.com.magri.totem

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ProgressBar

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )

        val container = FrameLayout(this)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
        }
        webView = WebView(this)
        container.addView(webView, FrameLayout.LayoutParams(-1, -1))
        container.addView(progress, FrameLayout.LayoutParams(-1, dp(3)))
        setContentView(container)

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            userAgentString = "$userAgentString TotemMagri/1.0"
        }
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                progress.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                progress.visibility = View.GONE
                if (url?.startsWith(LOGIN_URL) == true) {
                    view?.evaluateJavascript(AUTO_LOGIN_SCRIPT, null)
                }
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                return uri.scheme != "https"
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean =
                url != null && !url.startsWith("https://")
        }

        if (savedInstanceState != null) webView.restoreState(savedInstanceState)
        else webView.loadUrl(LOGIN_URL)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val LOGIN_URL = "https://app.shootinghouse.com.br/login"

        // Dedicated kiosk account only. Embedded APK secrets can be extracted.
        private const val KIOSK_USERNAME = "totemmagri"
        private const val KIOSK_PASSWORD = "Totem123"

        private val AUTO_LOGIN_SCRIPT = """
            (function () {
              if (window.__magriAutoLoginInstalled) return;
              window.__magriAutoLoginInstalled = true;
              const username = ${JSON.stringify(KIOSK_USERNAME)};
              const password = ${JSON.stringify(KIOSK_PASSWORD)};
              const fill = () => {
                const fields = Array.from(document.querySelectorAll('input'));
                const user = fields.find(e => /user|email|login/i.test((e.name||'')+' '+(e.id||'')+' '+(e.placeholder||'')))
                  || fields.find(e => e.type !== 'password' && e.type !== 'hidden');
                const pass = fields.find(e => e.type === 'password');
                if (!user || !pass) return false;
                const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
                setter.call(user, username);
                user.dispatchEvent(new Event('input', {bubbles:true}));
                user.dispatchEvent(new Event('change', {bubbles:true}));
                setter.call(pass, password);
                pass.dispatchEvent(new Event('input', {bubbles:true}));
                pass.dispatchEvent(new Event('change', {bubbles:true}));
                const form = pass.form || user.form;
                const submit = form?.querySelector('button[type=submit],input[type=submit],button:not([type])');
                if (form) {
                  if (form.requestSubmit) form.requestSubmit(submit || undefined);
                  else form.submit();
                  return true;
                }
                if (submit) { submit.click(); return true; }
                return false;
              };
              let attempts = 0;
              const timer = setInterval(() => {
                attempts++;
                if (fill() || attempts >= 30) clearInterval(timer);
              }, 500);
              new MutationObserver(() => fill())
                .observe(document.documentElement, {childList:true,subtree:true});
            })();
        """.trimIndent()
    }
}
