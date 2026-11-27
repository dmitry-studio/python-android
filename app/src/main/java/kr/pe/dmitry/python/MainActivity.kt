
package kr.pe.dmitry.python

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.webkit.JsPromptResult
import android.webkit.MimeTypeMap
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONObject
import org.json.JSONTokener
import java.util.Locale

class MainActivity : AppCompatActivity() {

    // 웹페이지 주소
    private val pageUrl = "https://hub.dmitry.pe.kr/python/"

    private val privacyPolicyUrl =
        "https://github.com/dmitry-studio/python-android/blob/main/PRIVACY_POLICY.md"

    // 화면 구성 요소
    private lateinit var webView: WebView
    private lateinit var loadingScreen: View
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var retryButton: Button

    // 로딩 상태
    private var loadFailed = false

    // 파일 업로드 및 다운로드 데이터
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var downloadData: ByteArray? = null

    // 파일 업로드 결과 처리
    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        val files = if (result.resultCode == Activity.RESULT_OK) {
            WebChromeClient.FileChooserParams.parseResult(
                result.resultCode,
                result.data
            )
        } else {
            null
        }

        filePathCallback?.onReceiveValue(files)
        filePathCallback = null
    }

    // 파일 다운로드 저장 처리
    private val saveFileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        try {
            val uri = result.data?.data
            val data = downloadData

            if (
                result.resultCode == Activity.RESULT_OK &&
                uri != null &&
                data != null
            ) {
                val stream = contentResolver.openOutputStream(uri)
                    ?: error("Cannot open file")

                stream.use {
                    it.write(data)
                }

                Toast.makeText(
                    this,
                    "File saved",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Failed to save file",
                Toast.LENGTH_SHORT
            ).show()
        } finally {
            downloadData = null
        }
    }

    // 앱 초기화
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        // 화면 요소 초기화
        webView = findViewById(R.id.webView)
        loadingScreen = findViewById(R.id.loadingScreen)
        progressBar = findViewById(R.id.progressBar)
        statusText = findViewById(R.id.statusText)
        retryButton = findViewById(R.id.retryButton)

        // 앱 정보 버튼
        findViewById<View>(R.id.infoButton).setOnClickListener {
            showAppInfo()
        }

        // 재시도 버튼
        retryButton.setOnClickListener {
            loadPage()
        }

        // WebView 설정
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        // 웹페이지 로딩 및 오류 처리
        webView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(
                view: WebView,
                url: String
            ) {
                super.onPageFinished(view, url)

                if (!loadFailed && isTrustedPage(url)) {

                    installDownloadHandler(view)

                    loadingScreen.visibility = View.GONE
                    webView.visibility = View.VISIBLE
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                super.onReceivedError(view, request, error)

                if (request.isForMainFrame && !loadFailed) {

                    if (!isInternetAvailable()) {
                        showError(
                            "No internet connection.\n" +
                                    "Please check your network connection."
                        )
                    } else {
                        showError(
                            "Unable to load the page.\n" +
                                    "Please try again."
                        )
                    }
                }
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                errorResponse: WebResourceResponse
            ) {
                super.onReceivedHttpError(
                    view,
                    request,
                    errorResponse
                )

                if (request.isForMainFrame && !loadFailed) {
                    showError(
                        "Server error (${errorResponse.statusCode}).\n" +
                                "Please try again."
                    )
                }
            }

            // 지정된 웹페이지 외부로 이동 방지
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                return request.isForMainFrame &&
                        !isTrustedPage(request.url.toString())
            }
        }

        // 파일 업로드 및 다운로드 연동
        webView.webChromeClient = object : WebChromeClient() {

            // 파일 업로드 처리
            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {

                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback

                return try {
                    val intent = fileChooserParams?.createIntent()
                        ?: throw IllegalStateException()

                    fileChooserLauncher.launch(intent)
                    true

                } catch (e: Exception) {
                    filePathCallback?.onReceiveValue(null)
                    filePathCallback = null
                    true
                }
            }

            // JavaScript 다운로드 메시지 처리
            override fun onJsPrompt(
                view: WebView,
                url: String,
                message: String,
                defaultValue: String?,
                result: JsPromptResult
            ): Boolean {

                if (!isTrustedPage(url) ||
                    message != "DMITRY_DOWNLOAD_READY"
                ) {
                    return super.onJsPrompt(
                        view,
                        url,
                        message,
                        defaultValue,
                        result
                    )
                }

                result.confirm("OK")

                view.evaluateJavascript(
                    """
                    (function() {
                        const data = window.__androidDownload;
                        window.__androidDownload = null;
                        return data ? JSON.stringify(data) : null;
                    })();
                    """.trimIndent()
                ) { response ->

                    try {
                        if (downloadData != null) {
                            return@evaluateJavascript
                        }

                        val json = JSONTokener(response)
                            .nextValue() as String

                        val obj = JSONObject(json)

                        val fileName = obj.getString("name")
                            .substringAfterLast('/')
                            .substringAfterLast('\\')
                            .ifBlank { "download.txt" }

                        val encoded = obj.getString("data")

                        require(encoded.length <= 16 * 1024 * 1024)

                        downloadData = Base64.decode(
                            encoded,
                            Base64.DEFAULT
                        )

                        // 파일 확장자에 맞는 저장 요청
                        val intent = Intent(
                            Intent.ACTION_CREATE_DOCUMENT
                        ).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = getMimeType(fileName)
                            putExtra(Intent.EXTRA_TITLE, fileName)
                        }

                        saveFileLauncher.launch(intent)

                    } catch (e: Exception) {
                        downloadData = null

                        Toast.makeText(
                            this@MainActivity,
                            "Download failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                return true
            }
        }

        // 최초 웹페이지 로딩
        loadPage()
    }

    // 앱 정보 및 개인정보처리방침
    private fun showAppInfo() {
        AlertDialog.Builder(this)
            .setTitle(R.string.app_name)
            .setMessage("Developer: Dmitry Studio")
            .setPositiveButton("Privacy Policy") { _, _ ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl)))
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(this, "No browser available", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // 파일 확장자에 따른 MIME Type 반환
    private fun getMimeType(fileName: String): String {

        val extension = fileName
            .substringAfterLast('.', "")
            .lowercase(Locale.ROOT)

        return when (extension) {
            "py" -> "text/x-python"
            "txt" -> "text/plain"
            "json" -> "application/json"
            "csv" -> "text/csv"
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js" -> "text/javascript"
            "xml" -> "application/xml"
            "md" -> "text/markdown"

            else -> MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(extension)
                ?: "application/octet-stream"
        }
    }

    // 인터넷 연결 상태 확인
    private fun isInternetAvailable(): Boolean {

        val manager = getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

        val network = manager.activeNetwork
            ?: return false

        val capabilities = manager.getNetworkCapabilities(network)
            ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) && capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }

    // 웹페이지 로딩
    private fun loadPage() {

        loadFailed = true
        webView.stopLoading()
        loadFailed = false

        webView.visibility = View.INVISIBLE
        loadingScreen.visibility = View.VISIBLE

        progressBar.visibility = View.VISIBLE
        retryButton.visibility = View.GONE
        statusText.text = "Loading..."

        if (!isInternetAvailable()) {
            showError(
                "No internet connection.\n" +
                        "Please check your network connection."
            )
            return
        }

        webView.loadUrl(pageUrl)
    }

    // 오류 화면 표시
    private fun showError(message: String) {

        loadFailed = true

        webView.stopLoading()
        webView.visibility = View.INVISIBLE
        loadingScreen.visibility = View.VISIBLE

        progressBar.visibility = View.GONE
        statusText.text = message
        retryButton.visibility = View.VISIBLE
    }

    // 허용된 웹페이지 확인
    private fun isTrustedPage(url: String): Boolean {

        val uri = Uri.parse(url)

        return uri.scheme == "https" &&
                uri.host == "hub.dmitry.pe.kr" &&
                (uri.port == -1 || uri.port == 443) &&
                uri.path.orEmpty().startsWith("/python/")
    }

    // Blob 다운로드 처리용 JavaScript 삽입
    private fun installDownloadHandler(webView: WebView) {

        webView.evaluateJavascript(
            """
            (function() {
                if (window.__androidDownloadInstalled) return;

                window.__androidDownloadInstalled = true;

                const originalClick =
                    HTMLAnchorElement.prototype.click;

                HTMLAnchorElement.prototype.click = function() {

                    if (
                        this.hasAttribute('download') &&
                        this.href.startsWith('blob:')
                    ) {
                        const fileName =
                            this.download || 'download.txt';

                        fetch(this.href)
                            .then(response => response.blob())
                            .then(blob => {
                                if (blob.size > 10 * 1024 * 1024) {
                                    throw new Error('File too large');
                                }

                                const reader = new FileReader();

                                reader.onload = function() {
                                    window.__androidDownload = {
                                        name: fileName,
                                        data: reader.result.split(',')[1]
                                    };

                                    window.prompt(
                                        'DMITRY_DOWNLOAD_READY', ''
                                    );
                                };

                                reader.onerror = function() {
                                    alert('Download failed');
                                };

                                reader.readAsDataURL(blob);
                            })
                            .catch(() => {
                                alert('Download failed');
                            });

                        return;
                    }

                    return originalClick.call(this);
                };
            })();
            """.trimIndent(),
            null
        )
    }
}
