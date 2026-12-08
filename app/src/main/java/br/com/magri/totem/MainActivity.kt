package br.com.magri.totem

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private data class KioskCredentials(val username: String, val password: String)

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    private lateinit var splash: FrameLayout
    private lateinit var splashLogo: ImageView

    private var credentials: KioskCredentials? = null
    private var pendingWebPermission: PermissionRequest? = null
    private var pendingWebResources: Array<String> = emptyArray()
    private var pendingGeoCallback: GeolocationPermissions.Callback? = null
    private var pendingGeoOrigin: String? = null
    private var pendingFileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingCaptureUri: Uri? = null
    private var pendingCaptureFile: File? = null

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

        val root = FrameLayout(this)
        webView = WebView(this)
        root.addView(webView, FrameLayout.LayoutParams(-1, -1))

        splash = FrameLayout(this).apply {
            setBackgroundColor(Color.WHITE)
        }
        splashLogo = ImageView(this).apply {
            setImageBitmap(createCircularLogoBitmap())
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            // Keep the source badge circular and leave an even white margin around it.
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        splash.addView(
            splashLogo,
            FrameLayout.LayoutParams(dp(210), dp(210), Gravity.CENTER)
        )
        updateSplashLogoSize()
        root.addView(splash)

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
        }
        root.addView(
            progress,
            FrameLayout.LayoutParams(-1, dp(3), Gravity.TOP)
        )
        setContentView(root)

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            setGeolocationEnabled(true)
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = true
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            userAgentString = userAgentString + " TotemMagri/1.1.6"
        }
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }

            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (!isTrustedOrigin(request.origin.toString())) {
                        request.deny()
                        return@runOnUiThread
                    }

                    val allowedResources = request.resources.filter {
                        it == PermissionRequest.RESOURCE_VIDEO_CAPTURE ||
                            it == PermissionRequest.RESOURCE_AUDIO_CAPTURE
                    }
                    if (allowedResources.isEmpty()) {
                        request.deny()
                        return@runOnUiThread
                    }

                    val requiredPermissions = mutableListOf<String>()
                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE in allowedResources &&
                        checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                    ) {
                        requiredPermissions.add(Manifest.permission.CAMERA)
                    }
                    if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in allowedResources &&
                        checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
                    ) {
                        requiredPermissions.add(Manifest.permission.RECORD_AUDIO)
                    }

                    if (requiredPermissions.isEmpty()) {
                        request.grant(allowedResources.toTypedArray())
                    } else {
                        pendingWebPermission?.deny()
                        pendingWebPermission = request
                        pendingWebResources = allowedResources.toTypedArray()
                        requestPermissions(
                            requiredPermissions.distinct().toTypedArray(),
                            REQUEST_WEB_MEDIA
                        )
                    }
                }
            }

            override fun onPermissionRequestCanceled(request: PermissionRequest) {
                if (pendingWebPermission == request) {
                    pendingWebPermission = null
                    pendingWebResources = emptyArray()
                }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String,
                callback: GeolocationPermissions.Callback
            ) {
                if (!isTrustedOrigin(origin)) {
                    callback.invoke(origin, false, false)
                    return
                }
                if (hasLocationPermission()) {
                    callback.invoke(origin, true, false)
                } else {
                    pendingGeoCallback = callback
                    pendingGeoOrigin = origin
                    requestPermissions(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ),
                        REQUEST_LOCATION
                    )
                }
            }

            override fun onShowFileChooser(
                view: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                if (filePathCallback == null || fileChooserParams == null ||
                    !isTrustedOrigin(view?.url ?: "")
                ) {
                    filePathCallback?.onReceiveValue(null)
                    return true
                }

                pendingFileCallback?.onReceiveValue(null)
                pendingFileCallback = filePathCallback

                val mimeTypes = fileChooserParams.acceptTypes
                    .flatMap { it.split(",") }
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()

                val picker = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = if (mimeTypes.size == 1) mimeTypes.first() else "*/*"
                    if (mimeTypes.size > 1) {
                        putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes.toTypedArray())
                    }
                    if (fileChooserParams.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                }

                val chooser = Intent.createChooser(picker, "Selecionar arquivo")
                val imageRequested = mimeTypes.isEmpty() ||
                    mimeTypes.any { it == "*/*" || it.startsWith("image/") }

                if (fileChooserParams.isCaptureEnabled && imageRequested) {
                    createPhotoCaptureIntent()?.let {
                        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(it))
                    }
                }

                return try {
                    startActivityForResult(chooser, REQUEST_FILE_CHOOSER)
                    true
                } catch (error: Exception) {
                    pendingFileCallback?.onReceiveValue(null)
                    pendingFileCallback = null
                    pendingCaptureUri = null
                    pendingCaptureFile = null
                    Toast.makeText(
                        this@MainActivity,
                        "Não foi possível abrir o seletor de arquivos.",
                        Toast.LENGTH_LONG
                    ).show()
                    true
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                progress.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                progress.visibility = View.GONE
                splash.visibility = View.GONE
                view?.evaluateJavascript(KIOSK_UI_CLEANUP_SCRIPT, null)

                if (url?.startsWith(LOGIN_URL) == true) {
                    credentials?.let { saved ->
                        view?.let { page ->
                            page.postDelayed({
                                page.evaluateJavascript(
                                    buildAutoLoginScript(saved.username, saved.password),
                                    null
                                )
                            }, 350)
                        }
                    }
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                return uri.scheme != "https"
            }

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                return url != null && !url.startsWith("https://")
            }
        }

        credentials = loadCredentials()
        if (credentials == null) {
            showFirstRunCredentialsDialog()
        } else {
            requestStartupPermissions()
        }
    }

    private fun requestStartupPermissions() {
        val wanted = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val missing = wanted.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            openPortal()
        } else {
            requestPermissions(missing.toTypedArray(), REQUEST_STARTUP)
        }
    }

    private fun createPhotoCaptureIntent(): Intent? {
        return try {
            val captureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            if (captureIntent.resolveActivity(packageManager) == null) return null

            val directory = File(cacheDir, "web_uploads").apply { mkdirs() }
            val imageFile = File.createTempFile("magri_upload_", ".jpg", directory)
            val imageUri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                imageFile
            )

            pendingCaptureFile = imageFile
            pendingCaptureUri = imageUri

            captureIntent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri)
            captureIntent.clipData = ClipData.newUri(contentResolver, "Imagem", imageUri)
            captureIntent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            captureIntent
        } catch (error: Exception) {
            pendingCaptureFile = null
            pendingCaptureUri = null
            null
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_FILE_CHOOSER) {
            val callback = pendingFileCallback
            if (callback != null) {
                var selected: Array<Uri>? = if (resultCode == RESULT_OK) {
                    WebChromeClient.FileChooserParams.parseResult(resultCode, data)
                } else {
                    null
                }

                if (resultCode == RESULT_OK && (selected == null || selected.isEmpty())) {
                    val captured = pendingCaptureUri
                    val file = pendingCaptureFile
                    if (captured != null && file != null && file.exists() && file.length() > 0) {
                        selected = arrayOf(captured)
                    }
                }

                callback.onReceiveValue(selected)
            }
            pendingFileCallback = null
            pendingCaptureUri = null
            pendingCaptureFile = null
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        when (requestCode) {
            REQUEST_STARTUP -> openPortal()

            REQUEST_WEB_MEDIA -> {
                val request = pendingWebPermission
                if (request != null) {
                    val grantedResources = pendingWebResources.filter { resource ->
                        when (resource) {
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE ->
                                checkSelfPermission(Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE ->
                                checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                                    PackageManager.PERMISSION_GRANTED
                            else -> false
                        }
                    }
                    if (grantedResources.isEmpty()) request.deny()
                    else request.grant(grantedResources.toTypedArray())
                }
                pendingWebPermission = null
                pendingWebResources = emptyArray()
            }

            REQUEST_LOCATION -> {
                val origin = pendingGeoOrigin
                val callback = pendingGeoCallback
                if (origin != null && callback != null) {
                    callback.invoke(origin, hasLocationPermission(), false)
                }
                pendingGeoOrigin = null
                pendingGeoCallback = null
            }
        }
    }

    private fun hasLocationPermission(): Boolean {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun isTrustedOrigin(value: String): Boolean {
        val uri = Uri.parse(value)
        val host = uri.host?.lowercase() ?: return false
        return uri.scheme == "https" &&
            (host == "shootinghouse.com.br" || host.endsWith(".shootinghouse.com.br"))
    }

    private fun showFirstRunCredentialsDialog() {
        val usernameField = EditText(this).apply {
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT
            setText(DEFAULT_USERNAME)
            hint = "Usuário"
        }
        val passwordField = EditText(this).apply {
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            hint = "Senha"
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), dp(4))
            addView(TextView(this@MainActivity).apply {
                text = "Informe a senha da conta do totem uma vez. Ela será protegida neste aparelho e usada automaticamente nas próximas aberturas."
                textSize = 14f
            })
            addView(usernameField, LinearLayout.LayoutParams(-1, dp(54)))
            addView(passwordField, LinearLayout.LayoutParams(-1, dp(54)))
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Configurar Totem Magri")
            .setView(content)
            .setPositiveButton("Salvar e entrar", null)
            .setNegativeButton("Entrar manualmente") { _, _ ->
                requestStartupPermissions()
            }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val username = usernameField.text.toString().trim()
                val password = passwordField.text.toString()
                if (username.isBlank() || password.isBlank()) {
                    Toast.makeText(this, "Preencha usuário e senha.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                try {
                    saveCredentials(KioskCredentials(username, password))
                    credentials = KioskCredentials(username, password)
                    dialog.dismiss()
                    requestStartupPermissions()
                } catch (error: Exception) {
                    Toast.makeText(
                        this,
                        "Não foi possível proteger as credenciais neste aparelho.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
        dialog.setCancelable(false)
        dialog.show()
    }

    private fun openPortal() {
        webView.loadUrl(LOGIN_URL)
    }

    private fun saveCredentials(value: KioskCredentials) {
        val payload = JSONObject()
            .put("username", value.username)
            .put("password", value.password)
            .toString()
            .toByteArray(Charsets.UTF_8)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateEncryptionKey())
        val encrypted = cipher.doFinal(payload)

        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(KEY_DATA, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    private fun loadCredentials(): KioskCredentials? {
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        val ivText = preferences.getString(KEY_IV, null) ?: return null
        val dataText = preferences.getString(KEY_DATA, null) ?: return null
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateEncryptionKey(),
                GCMParameterSpec(128, Base64.decode(ivText, Base64.NO_WRAP))
            )
            val clearText = cipher.doFinal(Base64.decode(dataText, Base64.NO_WRAP))
            val json = JSONObject(String(clearText, Charsets.UTF_8))
            KioskCredentials(
                json.getString("username"),
                json.getString("password")
            )
        } catch (error: Exception) {
            preferences.edit().clear().apply()
            null
        }
    }

    private fun getOrCreateEncryptionKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        val specification = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(specification)
        return generator.generateKey()
    }

    private fun buildAutoLoginScript(username: String, password: String): String {
        return AUTO_LOGIN_SCRIPT
            .replace("__MAGRI_USERNAME__", JSONObject.quote(username))
            .replace("__MAGRI_PASSWORD__", JSONObject.quote(password))
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateSplashLogoSize()
        // Keep immersive kiosk presentation after portrait/landscape transitions.
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        pendingWebPermission?.deny()
        pendingFileCallback?.onReceiveValue(null)
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun createCircularLogoBitmap(): Bitmap {
        val source = BitmapFactory.decodeResource(resources, R.drawable.magri_logo)
            ?: throw IllegalStateException("MAGRI logo resource could not be decoded")
        val side = minOf(source.width, source.height)
        val output = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        Canvas(output).drawCircle(side / 2f, side / 2f, side / 2f, paint)
        source.recycle()
        return output
    }

    private fun updateSplashLogoSize() {
        if (!::splashLogo.isInitialized) return
        val metrics = resources.displayMetrics
        val shortEdgePx = minOf(metrics.widthPixels, metrics.heightPixels)
        val sizePx = minOf(dp(210), (shortEdgePx * 0.62f).toInt())
        val params = splashLogo.layoutParams as? FrameLayout.LayoutParams
            ?: FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER)
        params.width = sizePx
        params.height = sizePx
        params.gravity = Gravity.CENTER
        splashLogo.layoutParams = params
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val LOGIN_URL = "https://app.shootinghouse.com.br/login"
        private const val DEFAULT_USERNAME = "totemmagri"
        private const val PREFERENCES = "totem_magri_auth"
        private const val KEY_ALIAS = "totem_magri_credentials_key"
        private const val KEY_IV = "iv"
        private const val KEY_DATA = "encrypted_data"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val REQUEST_STARTUP = 1001
        private const val REQUEST_WEB_MEDIA = 1002
        private const val REQUEST_LOCATION = 1003
        private const val REQUEST_FILE_CHOOSER = 1004

        // Removes Shooting House navigation chrome only inside this kiosk WebView.
        private val KIOSK_UI_CLEANUP_SCRIPT = """
            (function () {
              if (window.__magriKioskCleanupInstalled) return;
              window.__magriKioskCleanupInstalled = true;

              const hiddenAttr = 'data-magri-kiosk-hidden';
              const style = document.createElement('style');
              style.textContent = '[' + hiddenAttr + '="1"] {' +
                'display:none !important; visibility:hidden !important;' +
                'pointer-events:none !important; }';
              (document.head || document.documentElement).appendChild(style);

              const normalize = (value) => (value || '').toString()
                .normalize('NFD')
                .replace(/[\u0300-\u036f]/g, '')
                .replace(/\s+/g, ' ')
                .trim()
                .toLowerCase();

              const hide = (element) => {
                if (!element || element === document.body ||
                    element === document.documentElement) return;
                element.setAttribute(hiddenAttr, '1');
              };

              const hidePrintReceipt = () => {
                const controls = Array.from(document.querySelectorAll(
                  'button, a, input[type="button"], input[type="submit"], [role="button"], .btn, [class*="button"]'
                ));
                controls.forEach((element) => {
                  const label = normalize(
                    (element.innerText || element.textContent || '') + ' ' +
                    (element.getAttribute('aria-label') || '') + ' ' +
                    (element.getAttribute('title') || '') + ' ' +
                    (element.value || '')
                  );
                  if (label.includes('imprimir comprovante')) hide(element);
                });
              };

              const hideAccountDropdown = () => {
                const menus = Array.from(document.querySelectorAll(
                  '[role="menu"], .dropdown-menu, .mat-menu-panel, .MuiMenu-paper, ' +
                  '.ant-dropdown, .popover, [class*="dropdown"], [class*="user-menu"], ' +
                  '[class*="profile-menu"]'
                ));
                menus.forEach((menu) => {
                  const text = normalize(menu.innerText || menu.textContent || '');
                  if (text.includes('sair') && text.includes('magri')) hide(menu);
                });
              };

              const hideTopNavigation = () => {
                const semanticSelector =
                  'header, nav, [role="banner"], .navbar, .topbar, .app-header, ' +
                  '.main-header, [class*="navbar"], [class*="topbar"], ' +
                  '[class*="app-header"], [class*="main-header"]';

                const semantic = Array.from(document.body.querySelectorAll(semanticSelector));
                const broad = Array.from(document.body.querySelectorAll('div, section'));
                const candidates = Array.from(new Set(semantic.concat(broad)))
                  .map((element) => ({ element, rect: element.getBoundingClientRect() }))
                  .filter(({ element, rect }) =>
                    element.getAttribute(hiddenAttr) !== '1' &&
                    rect.width >= window.innerWidth * 0.78 &&
                    rect.top <= 8 &&
                    rect.bottom >= 45 &&
                    rect.bottom <= 185 &&
                    rect.height >= 45 &&
                    rect.height <= 185
                  );

                if (!candidates.length) return;
                const semanticCandidates = candidates.filter(({ element }) =>
                  element.matches(semanticSelector)
                );
                const pool = semanticCandidates.length ? semanticCandidates : candidates;
                pool.sort((a, b) =>
                  (b.rect.width * b.rect.height) - (a.rect.width * a.rect.height)
                );
                hide(pool[0].element);
              };

              const clean = () => {
                const path = window.location.pathname.toLowerCase();
                if ((path.endsWith('/login') || path.endsWith('/login/')) &&
                    document.querySelector('input[type="password"]')) return;
                hideTopNavigation();
                hideAccountDropdown();
                hidePrintReceipt();
              };

              clean();
              const observer = new MutationObserver(() => clean());
              observer.observe(document.documentElement, {
                childList: true,
                subtree: true
              });
              window.addEventListener('resize', clean, { passive: true });
              window.addEventListener('orientationchange', () => {
                window.setTimeout(clean, 250);
              }, { passive: true });
            })();
        """.trimIndent()

        private val AUTO_LOGIN_SCRIPT = """
            (function () {
              if (window.__magriAutoLoginInstalled) return;
              window.__magriAutoLoginInstalled = true;
              const username = __MAGRI_USERNAME__;
              const password = __MAGRI_PASSWORD__;
              let attempts = 0;
              let timer = null;
              let observer = null;

              const stopWatching = () => {
                if (timer) clearInterval(timer);
                if (observer) observer.disconnect();
              };
              const visible = (element) => {
                const style = window.getComputedStyle(element);
                return style.display !== 'none' &&
                       style.visibility !== 'hidden' &&
                       element.getClientRects().length > 0;
              };
              const setValue = (element, value) => {
                const setter = Object.getOwnPropertyDescriptor(
                  window.HTMLInputElement.prototype, 'value'
                ).set;
                setter.call(element, value);
                element.dispatchEvent(new Event('input', { bubbles: true }));
                element.dispatchEvent(new Event('change', { bubbles: true }));
              };
              const fillAndSubmit = () => {
                if (window.__magriLoginSubmitted) return true;
                const fields = Array.from(document.querySelectorAll('input'))
                  .filter((field) => visible(field) && !field.disabled && field.type !== 'hidden');
                const passwordField = fields.find((field) => field.type === 'password');
                if (!passwordField) return false;
                const usernameField =
                  fields.find((field) => field.autocomplete === 'username') ||
                  fields.find((field) =>
                    /user|email|login|cpf|document/i.test(
                      (field.name || '') + ' ' + (field.id || '') + ' ' +
                      (field.placeholder || '') + ' ' + (field.autocomplete || '')
                    ) && field.type !== 'password'
                  ) ||
                  fields.find((field) => field.type === 'email' ||
                    (field.type === 'text' && field !== passwordField));
                if (!usernameField) return false;
                setValue(usernameField, username);
                setValue(passwordField, password);
                const form = passwordField.form || usernameField.form ||
                  passwordField.closest('form') || usernameField.closest('form');
                const scope = form || document;
                const submitButton = Array.from(
                  scope.querySelectorAll('button, input[type="submit"], [role="button"]')
                ).find((button) => {
                  const label = ((button.innerText || '') + ' ' + (button.value || '') + ' ' +
                    (button.getAttribute('aria-label') || '')).toLowerCase();
                  return button.type === 'submit' || /entrar|acessar|login|continuar/.test(label);
                });
                window.__magriLoginSubmitted = true;
                if (submitButton) submitButton.click();
                else if (form && form.requestSubmit) form.requestSubmit();
                else if (form) form.submit();
                stopWatching();
                return true;
              };
              timer = setInterval(() => {
                attempts += 1;
                if (fillAndSubmit() || attempts >= 40) stopWatching();
              }, 500);
              observer = new MutationObserver(() => {
                if (fillAndSubmit()) stopWatching();
              });
              if (document.documentElement) {
                observer.observe(document.documentElement, { childList: true, subtree: true });
              }
              fillAndSubmit();
            })();
        """.trimIndent()
    }
}
