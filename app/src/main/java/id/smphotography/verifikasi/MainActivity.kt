package id.smphotography.verifikasi

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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
        web.addJavascriptInterface(CalendarBridge(), "AndroidCalendar")
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    inner class CalendarBridge {
        @JavascriptInterface
        fun addEvent(title: String, date: String, time: String, location: String, description: String) {
            runOnUiThread {
                try {
                    val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date) ?: return@runOnUiThread
                    val parts = time.split(":")
                    val start = Calendar.getInstance().apply {
                        this.time = day
                        set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull() ?: 9)
                        set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull() ?: 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val end = (start.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, 1) }
                    val intent = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI).apply {
                        putExtra(CalendarContract.Events.TITLE, title)
                        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.timeInMillis)
                        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.timeInMillis)
                        putExtra(CalendarContract.Events.EVENT_LOCATION, location)
                        putExtra(CalendarContract.Events.DESCRIPTION, description)
                        putExtra(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    android.widget.Toast.makeText(this@MainActivity, "Tidak dapat membuka aplikasi Kalender", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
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
                web.evaluateJavascript("(function(){return document.querySelector('#receipt')?.innerHTML || ''})()") { value ->
                    val decoded = value.removeSurrounding("\\\"").replace("\\\\n", "\\n").replace("\\\\\\\"", "\\\"").replace("\\\\\\\\", "\\\\")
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
