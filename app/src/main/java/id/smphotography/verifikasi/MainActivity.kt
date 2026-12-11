package id.smphotography.verifikasi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var printWeb: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = WebViewClient()
        web.webChromeClient = WebChromeClient()
        web.addJavascriptInterface(PrintBridge(), "AndroidPrint")
        web.addJavascriptInterface(ShareBridge(), "AndroidShare")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    inner class ShareBridge {
        @JavascriptInterface
        fun shareText(text: String) {
            runOnUiThread {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(send, "Kirim melalui"))
            }
        }
    }

    inner class PrintBridge {
        @JavascriptInterface
        fun printPage() {
            runOnUiThread {
                val manager = getSystemService(Context.PRINT_SERVICE) as PrintManager
                val target = WebView(this@MainActivity)
                target.settings.javaScriptEnabled = false
                target.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String) {
                        val adapter = view.createPrintDocumentAdapter("Struk-SM-PHOTOGRAPHY")
                        manager.print("Struk SM.PHOTOGRAPHY", adapter, PrintAttributes.Builder().build())
                    }
                }
                printWeb = target
                val html = web.evaluateJavascript("(function(){var r=document.querySelector('#receipt');return r?r.innerHTML:''})()", null)
                // Print from the dedicated receipt page using a JS callback to avoid printing the whole app.
                web.evaluateJavascript("(function(){return document.querySelector('#receipt')?.innerHTML || ''})()") { value ->
                    val decoded = value.removeSurrounding("\"").replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\")
                    val page = "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'><style>body{font-family:Arial,sans-serif;padding:18px;color:#18324d}.receipt{border:0!important}h2{color:#118EEA;text-align:center}hr{border:0;border-top:1px dashed #9dc9ec;margin:14px 0}.row{display:flex;justify-content:space-between;gap:16px;margin:9px 0}.row b{text-align:right}p{background:#fff8e8;padding:10px}</style></head><body>$decoded</body></html>"
                    target.loadDataWithBaseURL(null, page, "text/html", "UTF-8", null)
                }
            }
        }
    }

    override fun onDestroy() {
        printWeb?.destroy()
        web.destroy()
        super.onDestroy()
    }
}
