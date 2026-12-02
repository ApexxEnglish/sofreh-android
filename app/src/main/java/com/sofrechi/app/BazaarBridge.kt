package com.sofrechi.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.request.PurchaseRequest
import org.json.JSONArray
import org.json.JSONObject

/**
 * window.SofreBazaar in the web code.
 *
 * JS → Android: cfg(), sync(), restore(), buy(productId), share(title, text), copy(text), keepOn(on)
 * Android → JS: window.onBazaar(type, data) with type one of
 *   'subs'     data = [{productId, time, state, orderId}]  (active subscriptions on this Bazaar account)
 *   'bought'   data = {productId, time, state, orderId}
 *   'cancel'   the user closed Bazaar's payment page
 *   'nobazaar' Cafe Bazaar is not installed / not reachable
 *   'ready'    connected to Bazaar
 *   'error'    anything else went wrong
 */
class BazaarBridge(private val activity: AppCompatActivity, private val web: WebView) {

    private val main = Handler(Looper.getMainLooper())

    private val payment: Payment by lazy {
        val rsa = BuildConfig.BAZAAR_RSA
        val check = if (rsa.isBlank()) SecurityCheck.Disable else SecurityCheck.Enable(rsaPublicKey = rsa)
        Payment(context = activity, config = PaymentConfiguration(localSecurityCheck = check))
    }

    private var connection: Connection? = null
    private var connecting = false
    private val waiting = mutableListOf<() -> Unit>()

    // ---------- called from JavaScript (on a background thread, so everything hops to the main thread) ----------

    @JavascriptInterface
    fun cfg(): String = JSONObject()
        .put("prices", BuildConfig.PRICES_URL)
        .put("ai", BuildConfig.AI_URL)
        .toString()

    @JavascriptInterface
    fun sync() = withBazaar { querySubscriptions() }

    @JavascriptInterface
    fun restore() = withBazaar { querySubscriptions() }

    @JavascriptInterface
    fun buy(productId: String) = withBazaar { subscribe(productId) }

    @JavascriptInterface
    fun share(title: String, text: String) {
        main.post {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            try {
                activity.startActivity(Intent.createChooser(send, title))
            } catch (_: Exception) {
            }
        }
    }

    @JavascriptInterface
    fun copy(text: String) {
        main.post {
            val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("سفره‌چی", text))
        }
    }

    @JavascriptInterface
    fun keepOn(on: Boolean) {
        main.post {
            if (on) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // ---------- Cafe Bazaar ----------

    private fun withBazaar(action: () -> Unit) {
        main.post {
            if (connection?.getState() == ConnectionState.Connected) {
                action()
                return@post
            }
            waiting += action
            if (!connecting) connect()
        }
    }

    private fun connect() {
        if (!bazaarInstalled()) {
            waiting.clear()
            emit("nobazaar")
            return
        }
        connecting = true
        connection = payment.connect {
            connectionSucceed {
                connecting = false
                emit("ready")
                val todo = waiting.toList()
                waiting.clear()
                todo.forEach { it() }
            }
            connectionFailed {
                connecting = false
                waiting.clear()
                emit(if (bazaarInstalled()) "error" else "nobazaar")
            }
            disconnected {
                connecting = false
            }
        }
    }

    private fun querySubscriptions() {
        payment.getSubscribedProducts {
            querySucceed { list -> emit("subs", JSONArray().apply { list.forEach { put(json(it)) } }.toString()) }
            queryFailed { emit("error") }
        }
    }

    private fun subscribe(productId: String) {
        val request = PurchaseRequest(productId = productId, payload = "", dynamicPriceToken = null)
        payment.subscribeProduct(registry = activity.activityResultRegistry, request = request) {
            purchaseFlowBegan { }
            failedToBeginFlow { emit("error") }
            purchaseSucceed { emit("bought", json(it).toString()) }
            purchaseCanceled { emit("cancel") }
            purchaseFailed { emit("error") }
        }
    }

    private fun json(p: PurchaseInfo) = JSONObject()
        .put("productId", p.productId)
        .put("time", p.purchaseTime)
        .put("state", p.purchaseState.name)
        .put("orderId", p.orderId)

    private fun bazaarInstalled(): Boolean = try {
        activity.packageManager.getPackageInfo(BAZAAR_PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /** data is JSON (or null), so it is valid JavaScript as is */
    private fun emit(type: String, data: String = "null") {
        main.post {
            web.evaluateJavascript("window.onBazaar&&window.onBazaar('$type',$data)", null)
        }
    }

    fun disconnect() {
        try {
            connection?.disconnect()
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val BAZAAR_PACKAGE = "com.farsitel.bazaar"
    }
}
