package com.makran.vpn

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.net.Uri
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.text.InputType
import kotlin.concurrent.thread

/**
 * Makran VPN visual application — the screens are functional navigation prototypes.
 * The VPN connection, payment provider and subscription APIs are NOT live.
 */
class MainActivity : Activity() {
    private val ink = Color.rgb(20, 31, 65)
    private val navy = Color.rgb(14, 27, 66)
    private val violet = Color.rgb(106, 90, 238)
    private val blue = Color.rgb(59, 111, 246)
    private val muted = Color.rgb(112, 125, 156)
    private val paper = Color.rgb(246, 248, 254)
    private val pale = Color.rgb(236, 240, 255)
    private var selectedTab = 0
    private var selectedServer = "انتخاب خودکار"
    private var routingSmart = true
    private var bypassIran = true
    private var quotaBypass = true
    private lateinit var content: LinearLayout
    private lateinit var wireGuardController: WireGuardController
    private var pendingWireGuardConfig: String? = null
    private var gamingConfigInput: EditText? = null
    private var gamingStatus: TextView? = null
    private var aiFriendlyResults: LinearLayout? = null
    private var aiFriendlyStatus: TextView? = null
    private var serverListContainer: LinearLayout? = null
    private var serverProbeResults: List<ProbeResult> = emptyList()
    private var selectedServerConfig: String? = null

    companion object {
        private const val REQUEST_VPN_PERMISSION = 7201
        private const val REQUEST_WIREGUARD_FILE = 7202
    }

    private fun dp(n: Int) = (n * resources.displayMetrics.density + 0.5f).toInt()
    private fun bg(color: Int, radius: Int = 20, border: Int? = null) =
        GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
            if (border != null) setStroke(dp(1), border)
        }
    private fun gradient() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR, intArrayOf(navy, Color.rgb(39, 49, 124), violet)
    ).apply { cornerRadius = dp(28).toFloat() }
    private fun lp(h: Int = -2) = LinearLayout.LayoutParams(-1, h)
    private fun gap(h: Int = 14) = View(this).also { content.addView(it, lp(dp(h))) }
    private fun text(value: String, size: Float = 15f, color: Int = ink, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            textDirection = View.TEXT_DIRECTION_RTL
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setLineSpacing(dp(3).toFloat(), 1f)
        }
    private fun vertical(bgColor: Int = Color.TRANSPARENT, padding: Int = 0) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            if (padding > 0) setPadding(dp(padding), dp(padding), dp(padding), dp(padding))
            if (bgColor != Color.TRANSPARENT) background = bg(bgColor)
        }
    private fun row(vararg views: View): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            views.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f)) }
        }
    private fun addCard(title: String, subtitle: String, symbol: String = "✦", click: (() -> Unit)? = null) {
        val c = vertical(Color.WHITE, 17)
        c.addView(text("$symbol  $title", 17f, ink, true))
        val d = text(subtitle, 13f, muted); d.setPadding(0, dp(7), 0, 0); c.addView(d)
        c.elevation = dp(2).toFloat()
        if (click != null) c.setOnClickListener { click() }
        content.addView(c, lp()); gap(12)
    }
    private fun heading(title: String, subtitle: String = "") {
        val t = text(title, 25f, ink, true)
        content.addView(t)
        if (subtitle.isNotEmpty()) {
            val s = text(subtitle, 13f, muted)
            s.setPadding(0, dp(4), 0, 0); content.addView(s)
        }
        gap(22)
    }
    private fun button(caption: String, primary: Boolean = true, action: () -> Unit) {
        val b = TextView(this).apply {
            text = caption; textSize = 16f; gravity = Gravity.CENTER
            setTextColor(if (primary) Color.WHITE else blue)
            typeface = Typeface.DEFAULT_BOLD
            background = if (primary) GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(blue, violet)
            ).apply { cornerRadius = dp(17).toFloat() } else bg(pale, 17)
            setOnClickListener { action() }
        }
        content.addView(b, lp(dp(53))); gap(12)
    }
    private fun note(value: String) {
        val n = text(value, 12f, muted)
        n.setPadding(dp(12), dp(8), dp(12), dp(8))
        content.addView(n)
    }
    private fun switchRow(label: String, summary: String, checked: Boolean, callback: (Boolean) -> Unit) {
        val box = vertical(Color.WHITE, 16)
        val switch = Switch(this).apply {
            text = label; textSize = 15f; isChecked = checked
            setTextColor(ink); layoutDirection = View.LAYOUT_DIRECTION_RTL
            setOnCheckedChangeListener { _, state -> callback(state) }
        }
        box.addView(switch)
        box.addView(text(summary, 12f, muted))
        content.addView(box); gap(12)
    }
    private fun info(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        wireGuardController = WireGuardController(applicationContext)
        show("home")
    }

    @Deprecated("Deprecated in Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_VPN_PERMISSION -> {
                val config = pendingWireGuardConfig
                pendingWireGuardConfig = null
                if (resultCode == RESULT_OK && config != null) connectGaming(config)
                else gamingStatus?.text = "مجوز VPN داده نشد؛ اتصال برقرار نشد."
            }
            REQUEST_WIREGUARD_FILE -> {
                val uri: Uri = data?.data ?: return
                try {
                    val config = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("امکان خواندن فایل وجود ندارد.")
                    gamingConfigInput?.setText(config)
                    gamingStatus?.text = "فایل کانفیگ بارگذاری شد. برای اتصال، دکمه اتصال را بزنید."
                } catch (error: Exception) {
                    gamingStatus?.text = "خواندن فایل ناموفق بود: ${error.message}"
                }
            }
        }
    }

    private fun show(page: String) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(paper)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(navy)
            setPadding(dp(22), dp(15), dp(22), dp(15))
        }
        val brand = text("◈  مکران VPN", 21f, Color.WHITE, true)
        toolbar.addView(brand, LinearLayout.LayoutParams(0, dp(48), 1f))
        val account = text("☻", 30f, Color.WHITE)
        account.setOnClickListener { show("account") }
        toolbar.addView(account)
        root.addView(toolbar)
        content = vertical()
        content.setPadding(dp(19), dp(23), dp(19), dp(24))
        val scroller = ScrollView(this).apply {
            clipToPadding = false; isFillViewport = true
            addView(content)
        }
        root.addView(scroller, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply {
            setBackgroundColor(Color.WHITE); gravity = Gravity.CENTER
        }
        listOf(Triple("⌂", "خانه", "home"), Triple("◉", "سرورها", "servers"),
            Triple("◇", "اشتراک", "plans"), Triple("⚙", "تنظیمات", "settings"))
            .forEach { (symbol, caption, destination) ->
                val active = (page == destination)
                val tab = TextView(this).apply {
                    text = "$symbol\n$caption"; gravity = Gravity.CENTER
                    textSize = 13f; setTextColor(if (active) blue else muted)
                    setPadding(0, dp(7), 0, dp(6))
                    setOnClickListener { show(destination) }
                }
                nav.addView(tab, LinearLayout.LayoutParams(0, dp(62), 1f))
            }
        root.addView(nav)
        setContentView(root)

        when (page) {
            "splash" -> splash()
            "onboarding" -> onboarding()
            "login" -> login()
            "home" -> home()
            "servers" -> servers()
            "gaming" -> gaming()
            "ai_friendly" -> aiFriendly()
            "scan" -> scan()
            "results" -> results()
            "plans" -> plans()
            "payment" -> payment()
            "account" -> account()
            "settings" -> settings()
            "usage" -> usage()
            "activation" -> activation()
            else -> home()
        }
    }

    private fun splash() {
        gap(65); heading("مکران VPN", "اینترنت سریع، پایدار و قابل اعتماد")
        addCard("اتصال هوشمند", "سرور مناسب براساس کیفیت ارتباط انتخاب می‌شود.", "✦")
        button("شروع") { show("onboarding") }
    }
    private fun onboarding() {
        heading("آزادی در ارتباط", "یک تجربه ساده برای اتصال مطمئن")
        addCard("سرورهای هوشمند", "بررسی کیفیت و پیشنهاد سرورهای مناسب", "✧")
        addCard("حفاظت از حریم خصوصی", "تنظیمات تفکیک ترافیک و کنترل مسیر", "◇")
        addCard("مدیریت اشتراک", "مشاهده اعتبار و وضعیت حساب", "▣")
        button("ادامه") { show("login") }
    }
    private fun login() {
        heading("خوش آمدید", "ورود و ثبت‌نام در حساب کاربری")
        val email = EditText(this).apply {
            hint = "ایمیل یا شماره موبایل"; textDirection = View.TEXT_DIRECTION_LTR
            background = bg(Color.WHITE); setPadding(dp(15),dp(15),dp(15),dp(15))
        }
        content.addView(email, lp()); gap()
        val password = EditText(this).apply {
            hint = "رمز عبور"; inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            background = bg(Color.WHITE); setPadding(dp(15),dp(15),dp(15),dp(15))
        }
        content.addView(password, lp()); gap()
        button("ورود به حساب") { info("ورود واقعی پس از اتصال به SiteBackend فعال می‌شود.") }
        button("ادامه در حالت مهمان", false) { show("home") }
    }
    private fun home() {
        heading("سلام، خوش آمدید 👋", "وضعیت اتصال و سرور انتخابی")
        val hero = vertical(padding = 23).apply { background = gradient() }
        hero.addView(text("وضعیت اتصال", 15f, Color.rgb(204,212,255)))
        val status = text("◉  قطع اتصال", 26f, Color.WHITE, true)
        status.setPadding(0, dp(22), 0, dp(19)); hero.addView(status)
        hero.addView(text("برای اتصال واقعی، ادغام هسته Xray لازم است.", 13f, Color.WHITE))
        val connect = TextView(this).apply {
            text = "⏻   اتصال"; textSize = 19f; setTextColor(navy)
            gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
            background = bg(Color.WHITE, 20); setOnClickListener {
                info("اتصال VPN هنوز پیاده‌سازی نشده است؛ ترافیک دستگاه تغییر نکرد.")
            }
        }
        hero.addView(connect, lp(dp(65)))
        content.addView(hero); gap(18)
        addCard("Gaming VPN با WireGuard", "اتصال با فایل کانفیگ اختصاصی بازی", "🎮") { show("gaming") }
        addCard("سرور انتخابی", selectedServer + "  ←  تغییر سرور", "🌐") { show("servers") }
        addCard("انتخاب هوشمند", "اندازه‌گیری دسترسی TCP به سرورهای واردشده", "⚡") { show("scan") }
        addCard("AI Friendly", "V2Ray، WARP و پراکسی تلگرام در یک سرویس مستقل", "✦") { show("ai_friendly") }
        addCard("اشتراک من", "فعلاً هیچ اشتراک تأییدشده‌ای ثبت نشده است.", "✧") { show("plans") }
        addCard("گزارش مصرف", "نمایش مصرف پس از اتصال سامانه واقعی", "▥") { show("usage") }
    }
    private fun servers() {
        heading("انتخاب سرور", "انتخاب خودکار بر اساس کیفیت شبکه یا انتخاب دستی")
        addCard("سرور انتخاب‌شده", selectedServer, "🌐")
        note("فهرست کانفیگ‌های V2Ray از منبع عمومی دریافت می‌شود. آزمون فعلی فقط زمان برقراری TCP تا میزبان و پورت را می‌سنجد؛ موفقیت Handshake یا کیفیت تونل را تضمین نمی‌کند.")
        button("دریافت و بررسی سرورها") { loadServerDirectory() }
        button("انتخاب خودکار بهترین سرور", false) { selectServerAutomatically() }
        val list = vertical()
        serverListContainer = list
        content.addView(list, lp())
        if (serverProbeResults.isNotEmpty()) renderServerResults(serverProbeResults)
        else note("هنوز فهرست سرورها دریافت نشده است.")
    }

    private fun loadServerDirectory(autoSelectAfterProbe: Boolean = false) {
        serverListContainer?.removeAllViews()
        info("در حال دریافت کانفیگ‌های MCI و MTN و بررسی دسترسی سرورها...")
        thread {
            try {
                val paths = listOf("mci", "mtn").flatMap { carrier ->
                    (1..4).map { "$carrier/sub_$it.txt" }
                }
                val links = LinkedHashSet<String>()
                paths.forEach { path ->
                    val encoded = fetchAiFriendlyText(path).filterNot { it.isWhitespace() }
                    val decoded = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
                    String(decoded, Charsets.UTF_8).lineSequence()
                        .map { it.trim() }
                        .filter { it.startsWith("vless://", true) || it.startsWith("vmess://", true) ||
                            it.startsWith("trojan://", true) || it.startsWith("ss://", true) }
                        .forEach { links.add(it) }
                }
                val profiles = links.mapNotNull(ServerRanking::parse)
                    .distinctBy { it.protocol + "://" + it.host + ":" + it.port }
                if (profiles.isEmpty()) throw IllegalStateException("هیچ کانفیگ قابل بررسی پیدا نشد.")
                val ranked = ServerRanking.rank(profiles)
                runOnUiThread {
                    serverProbeResults = ranked
                    renderServerResults(ranked)
                    info("بررسی تمام شد: ${profiles.size} سرور شناسایی شد.")
                    if (autoSelectAfterProbe) selectBestAvailableServer()
                }
            } catch (error: Exception) {
                runOnUiThread {
                    serverListContainer?.removeAllViews()
                    serverListContainer?.addView(text("دریافت یا بررسی سرورها ناموفق بود: ${error.message}", 13f, muted))
                }
            }
        }
    }

    private fun renderServerResults(results: List<ProbeResult>) {
        val target = serverListContainer ?: return
        target.removeAllViews()
        if (results.isEmpty()) {
            target.addView(text("سرور قابل دسترسی پیدا نشد.", 14f, muted))
            return
        }
        results.forEachIndexed { index, result ->
            val card = vertical(Color.WHITE, 15)
            val latency = result.latencyMs?.let { "$it ms" } ?: "بدون پاسخ TCP"
            card.addView(text("${index + 1}. ${result.server.name}", 15f, ink, true))
            card.addView(text("${result.server.protocol.uppercase()}  •  ${result.server.host}:${result.server.port}", 12f, muted))
            card.addView(text("پینگ TCP: $latency  •  دسترسی: ${(result.successRate * 100).toInt()}٪", 12f, muted))
            val choose = TextView(this).apply {
                text = "انتخاب دستی این سرور"
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(blue)
                setPadding(0, dp(8), 0, dp(3))
                setOnClickListener { selectServerManually(result.server) }
            }
            card.addView(choose)
            val params = lp()
            params.bottomMargin = dp(10)
            target.addView(card, params)
        }
    }

    private fun selectServerManually(server: ServerProfile) {
        selectedServer = "دستی: ${server.name}"
        selectedServerConfig = server.rawConfig
        info("سرور انتخاب شد. برای اتصال واقعی هنوز باید موتور Xray به سرویس VPN متصل شود.")
        show("home")
    }

    private fun selectServerAutomatically() {
        if (serverProbeResults.isEmpty()) {
            loadServerDirectory(autoSelectAfterProbe = true)
            return
        }
        selectBestAvailableServer()
    }

    private fun selectBestAvailableServer() {
        val best = serverProbeResults.firstOrNull { it.latencyMs != null && it.successRate > 0.0 }
        if (best == null) {
            info("هیچ سرور پاسخ‌گویی پیدا نشد؛ انتخاب خودکار انجام نشد.")
            return
        }
        selectedServer = "خودکار: ${best.server.name} • ${best.latencyMs} ms"
        selectedServerConfig = best.server.rawConfig
        info("بهترین گزینه بر اساس آزمون TCP انتخاب شد. این انتخاب هنوز اتصال VPN را برقرار نمی‌کند.")
        show("home")
    }

    private fun scan() { servers() }

    private fun gaming() {
        heading("Gaming VPN", "اتصال WireGuard با کانفیگ سرور خودت")
        addCard("موتور اتصال", "WireGuard رسمی • تونل رمزنگاری‌شده Android", "🎮")
        note("برای اتصال، باید فایل .conf معتبر از سرور WireGuard داشته باشی. هیچ سرور آزمایشی یا کلید ساختگی داخل برنامه قرار نداده‌ام.")
        val input = EditText(this).apply {
            hint = "[Interface]\\nPrivateKey = ...\\nAddress = ...\\nDNS = ...\\n\\n[Peer]\\nPublicKey = ...\\nEndpoint = host:51820\\nAllowedIPs = 0.0.0.0/0, ::/0"
            minLines = 9
            maxLines = 16
            gravity = Gravity.TOP
            setSingleLine(false)
            textDirection = View.TEXT_DIRECTION_LTR
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            background = bg(Color.WHITE)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        gamingConfigInput = input
        content.addView(input, lp())
        gap(12)
        button("انتخاب فایل کانفیگ WireGuard") {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
            }
            startActivityForResult(intent, REQUEST_WIREGUARD_FILE)
        }
        val status = text("وضعیت: قطع اتصال", 14f, muted)
        gamingStatus = status
        content.addView(status)
        gap(12)
        button("اتصال به سرور گیمینگ") {
            val config = input.text.toString()
            if (config.isBlank()) {
                status.text = "ابتدا فایل کانفیگ WireGuard را وارد کن."
            } else {
                try {
                    val permissionIntent = VpnService.prepare(this)
                    if (permissionIntent != null) {
                        pendingWireGuardConfig = config
                        startActivityForResult(permissionIntent, REQUEST_VPN_PERMISSION)
                    } else {
                        connectGaming(config)
                    }
                } catch (error: Exception) {
                    status.text = "خطا در آماده‌سازی VPN: ${error.message}"
                }
            }
        }
        button("قطع اتصال WireGuard", false) { disconnectGaming() }
        note("کلید خصوصی فقط برای اجرای اتصال در حافظه برنامه استفاده می‌شود؛ در تنظیمات یا گزارش‌ها ذخیره نمی‌شود. تا وقتی تونل فعال است، VPN دیگری را هم‌زمان روشن نکن.")
        note("پینگ، جیتر و Packet Loss بازی هنوز اندازه‌گیری نمی‌شوند؛ برای این کار به سرورهای گیمینگ و مقصدهای واقعی نیاز است.")
    }

    private fun connectGaming(config: String) {
        gamingStatus?.text = "در حال بررسی کانفیگ و راه‌اندازی تونل..."
        thread {
            try {
                wireGuardController.connect(config)
                runOnUiThread {
                    gamingStatus?.text = "وضعیت: درخواست اتصال ارسال شد. برقراری Handshake به دسترسی سرور وابسته است."
                    info("درخواست راه‌اندازی تونل WireGuard انجام شد.")
                }
            } catch (error: Exception) {
                runOnUiThread {
                    gamingStatus?.text = "اتصال ناموفق: ${error.message}"
                    info("اتصال WireGuard برقرار نشد.")
                }
            }
        }
    }

    private fun disconnectGaming() {
        gamingStatus?.text = "در حال قطع تونل..."
        thread {
            try {
                wireGuardController.disconnect()
                runOnUiThread {
                    gamingStatus?.text = "وضعیت: قطع اتصال"
                    info("تونل WireGuard قطع شد.")
                }
            } catch (error: Exception) {
                runOnUiThread {
                    gamingStatus?.text = "خطا هنگام قطع اتصال: ${error.message}"
                }
            }
        }
    }


    // Independent public-configuration directory; this does not imply a live VPN engine.
    private fun aiFriendly() {
        heading("AI Friendly", "سرویس مستقل کانفیگ‌ها و ابزارهای ارتباطی")
        addCard("V2Ray", "کانفیگ‌های VLESS، VMess، Trojan و Shadowsocks از فهرست‌های اپراتوری", "◈")
        button("دریافت کانفیگ‌های V2Ray") { loadAiFriendly("v2ray") }
        addCard("WARP", "پروفایل‌های Cloudflare WARP و Warp-on-WARP", "☁")
        button("دریافت پروفایل‌های WARP", false) { loadAiFriendly("warp") }
        addCard("Telegram Proxy", "پراکسی‌های MTProto و لینک‌های اتصال تلگرام", "✈")
        button("دریافت پراکسی‌های تلگرام", false) { loadAiFriendly("telegram") }
        val status = text("برای دریافت اطلاعات، یکی از دسته‌ها را انتخاب کن.", 13f, muted)
        aiFriendlyStatus = status
        content.addView(status)
        gap(8)
        val results = vertical()
        aiFriendlyResults = results
        content.addView(results, lp())
        note("این منابع عمومی و شخص ثالث هستند. نمایش کانفیگ به معنی سالم‌بودن، امن‌بودن یا آنلاین‌بودن آن نیست.")
    }

    private fun aiFriendlyCard(title: String, subtitle: String, actionText: String, action: () -> Unit) {
        val box = vertical(Color.WHITE, 15)
        box.addView(text(title, 15f, ink, true))
        val detail = text(subtitle, 12f, muted)
        detail.setPadding(0, dp(5), 0, dp(8))
        box.addView(detail)
        val actionView = TextView(this).apply {
            text = actionText
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(blue)
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(2))
            setOnClickListener { action() }
        }
        box.addView(actionView)
        val params = lp()
        params.bottomMargin = dp(9)
        aiFriendlyResults?.addView(box, params)
    }

    private fun copyAiFriendly(value: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("AI Friendly", value))
        info("محتوا در کلیپ‌بورد کپی شد.")
    }

    private fun fetchAiFriendlyText(path: String): String {
        val url = java.net.URL("https://raw.githubusercontent.com/mahsanet/MahsaFreeConfig/main/$path")
        val connection = url.openConnection() as java.net.HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 12000
        connection.readTimeout = 15000
        connection.setRequestProperty("User-Agent", "MakoranVPN-AIFriendly/1.0")
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun loadAiFriendly(section: String) {
        val results = aiFriendlyResults ?: return
        results.removeAllViews()
        aiFriendlyStatus?.text = "در حال دریافت اطلاعات از مخزن MahsaFreeConfig..."
        thread {
            try {
                when (section) {
                    "v2ray" -> {
                        val paths = listOf("mci", "mtn").flatMap { carrier ->
                            (1..4).map { "$carrier/sub_$it.txt" }
                        }
                        val links = ArrayList<String>()
                        paths.forEach { sourcePath ->
                            val encoded = fetchAiFriendlyText(sourcePath).filterNot { it.isWhitespace() }
                            val decoded = String(
                                android.util.Base64.decode(encoded, android.util.Base64.DEFAULT),
                                Charsets.UTF_8
                            )
                            decoded.lineSequence().map { it.trim() }
                                .filter { it.startsWith("vless://", true) ||
                                    it.startsWith("vmess://", true) ||
                                    it.startsWith("trojan://", true) ||
                                    it.startsWith("ss://", true) }
                                .forEach { links.add(it) }
                        }
                        val unique = links.distinct()
                        runOnUiThread {
                            results.removeAllViews()
                            aiFriendlyStatus?.text = "${unique.size} کانفیگ از فهرست‌های MCI و MTN دریافت شد."
                            unique.forEachIndexed { index, link ->
                                val uri = Uri.parse(link)
                                val protocol = (uri.scheme ?: "config").uppercase()
                                val host = uri.host ?: "آدرس سرور"
                                val port = if (uri.port > 0) ":${uri.port}" else ""
                                val label = Uri.decode(uri.fragment ?: "")
                                val subtitle = listOf(label, "$host$port").filter { it.isNotBlank() }.joinToString(" • ")
                                aiFriendlyCard("$protocol  •  ${index + 1}", subtitle, "کپی لینک کانفیگ") {
                                    copyAiFriendly(link)
                                }
                            }
                            if (unique.isEmpty()) aiFriendlyStatus?.text = "کانفیگ معتبری در پاسخ منبع پیدا نشد."
                        }
                    }
                    "warp" -> {
                        val profiles = listOf(
                            "WARP" to "warp/warp.json",
                            "Warp-on-WARP" to "warp/WarpOnWarp.json"
                        ).map { (name, path) ->
                            val raw = fetchAiFriendlyText(path)
                            org.json.JSONObject(raw)
                            name to raw
                        }
                        runOnUiThread {
                            results.removeAllViews()
                            aiFriendlyStatus?.text = "۲ پروفایل WARP دریافت و از نظر JSON بررسی شد؛ موتور اتصال هنوز در مکران ادغام نشده است."
                            profiles.forEach { (name, raw) ->
                                aiFriendlyCard(name, "پروفایل خام Xray با WireGuard outbound", "کپی JSON پروفایل") {
                                    copyAiFriendly(raw)
                                }
                            }
                            aiFriendlyCard("محدودیت امنیتی", "این فایل‌ها شامل کلیدهای منتشرشده در مخزن عمومی هستند. آن‌ها را کلید خصوصی اختصاصی یا مناسب فعالیت حساس فرض نکن.", "مشاهده هشدار") { info("پروفایل عمومی WARP برای فعالیت حساس یا ناشناس‌ماندن تضمین‌شده مناسب نیست.") }
                        }
                    }
                    "telegram" -> {
                        val raw = fetchAiFriendlyText("telegram/index.json")
                        val json = org.json.JSONObject(raw)
                        val updated = json.optLong("last_updated", 0L)
                        val groups = ArrayList<Pair<String, List<String>>>()
                        val keys = json.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            if (key == "last_updated") continue
                            val array = json.optJSONArray(key) ?: continue
                            val items = ArrayList<String>()
                            for (i in 0 until array.length()) {
                                val link = array.optString(i)
                                if (link.startsWith("https://t.me/proxy") || link.startsWith("tg://proxy")) items.add(link)
                            }
                            groups.add(key to items)
                        }
                        runOnUiThread {
                            results.removeAllViews()
                            val stamp = if (updated > 0L) {
                                java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                                    .format(java.util.Date(updated * 1000L))
                            } else "نامشخص"
                            aiFriendlyStatus?.text = "آخرین زمان به‌روزرسانی منبع: $stamp"
                            groups.forEach { (group, links) ->
                                aiFriendlyCard(group, "${links.size} پراکسی منتشرشده", "فهرست پراکسی‌ها") { }
                                links.forEachIndexed { index, link ->
                                    aiFriendlyCard("$group • ${index + 1}", "پراکسی MTProto", "بازکردن در تلگرام") {
                                        try {
                                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
                                        } catch (error: Exception) {
                                            info("برنامه‌ای برای بازکردن لینک پراکسی پیدا نشد.")
                                        }
                                    }
                                }
                            }
                            if (groups.isEmpty()) aiFriendlyStatus?.text = "پراکسی‌ای در پاسخ منبع پیدا نشد."
                        }
                    }
                }
            } catch (error: Exception) {
                runOnUiThread {
                    aiFriendlyStatus?.text = "دریافت اطلاعات ناموفق بود: ${error.message ?: "خطای نامشخص"}"
                    results.removeAllViews()
                }
            }
        }
    }

    private fun results() {
        heading("نتایج بررسی", "نتایج واقعی در صفحه انتخاب هوشمند نمایش داده می‌شوند")
        addCard("سنجش کیفیت", "برای اجرای آزمون، کانفیگ وارد کنید", "⚡") { show("scan") }
        button("شروع تست") { show("scan") }
    }
    private fun plans() {
        heading("پلن‌های اشتراک", "اشتراک مناسب خود را انتخاب کنید")
        listOf(Triple("اقتصادی", "۳۰ روز • ۳۰ گیگابایت", "◈"),
            Triple("استاندارد", "۳۰ روز • ۶۰ گیگابایت", "✦"),
            Triple("حرفه‌ای", "۹۰ روز • ۲۰۰ گیگابایت", "◆"),
            Triple("سالانه", "۳۶۵ روز • شرایط قابل تنظیم", "◇")).forEach { (name, description, glyph) ->
            addCard(name, description + "\nقیمت هنوز تنظیم نشده است", glyph) { show("payment") }
        }
        button("کد فعال‌سازی دارم", false) { show("activation") }
    }
    private fun payment() {
        heading("پرداخت اشتراک", "ثبت سفارش و درگاه پرداخت")
        addCard("صورت‌حساب", "برای ثبت سفارش واقعی ابتدا باید بک‌اند و قیمت‌ها متصل شوند.", "▤")
        addCard("روش‌های پرداخت", "هیچ درگاه پرداختی در این نسخه فعال نیست.", "◇")
        button("پرداخت (غیرفعال)") { info("پرداخت فعال نیست و مبلغی دریافت نمی‌شود.") }
    }
    private fun activation() {
        heading("فعال‌سازی اشتراک", "کد دریافت‌شده را وارد کنید")
        val input = EditText(this).apply {
            hint = "MAKRAN-XXXX-XXXX"
            background = bg(Color.WHITE); setPadding(dp(16),dp(16),dp(16),dp(16))
        }
        content.addView(input, lp()); gap()
        button("اعتبارسنجی کد") { info("اعتبارسنجی باید در سرور انجام شود؛ هنوز متصل نیست.") }
    }
    private fun account() {
        heading("حساب کاربری", "مدیریت حساب و دسترسی‌ها")
        addCard("حساب مهمان", "برای ورود واقعی سرویس حساب کاربری لازم است.", "☻") { show("login") }
        addCard("وضعیت اشتراک", "اشتراک فعال ثبت نشده است.", "◇") { show("plans") }
        addCard("فعال‌سازی کد", "ورود کد اشتراک یا تمدید", "✦") { show("activation") }
        addCard("گزارش مصرف", "آمار و میزان حجم مصرف‌شده", "▥") { show("usage") }
    }
    private fun settings() {
        heading("تنظیمات", "شخصی‌سازی نحوه اتصال")
        switchRow("مسیریابی هوشمند", "تفکیک مسیر ترافیک داخلی و خارجی (در انتظار Xray)", routingSmart) { routingSmart = it }
        switchRow("اتصال مستقیم سایت‌های ایران", "براساس قواعد دامنه و IP (در انتظار Xray)", bypassIran) { bypassIran = it }
        switchRow("محاسبه‌نشدن مصرف داخلی", "منوط به پیکربندی صحیح مسیریابی و شمارنده سرور", quotaBypass) { quotaBypass = it }
        addCard("محافظت در برابر نشت DNS", "پس از پیاده‌سازی تونل VPN فعال خواهد شد.", "▣")
        addCard("درباره مکران VPN", "نسخه پیش‌نمایش رابط کاربری 0.3.0", "ⓘ")
        note("تغییر این گزینه‌ها فعلاً فقط در صفحه اعمال می‌شود و مسیر شبکه دستگاه را تغییر نمی‌دهد.")
    }
    private fun usage() {
        heading("آمار مصرف", "گزارش ارتباط و وضعیت اشتراک")
        addCard("مصرف ثبت‌شده VPN", "۰ مگابایت • موتور اتصال غیرفعال", "▥")
        addCard("ترافیک داخلی", "اطلاعاتی وجود ندارد.", "⌂")
        addCard("ترافیک خارجی", "اطلاعاتی وجود ندارد.", "🌐")
        addCard("اعتبار اشتراک", "هنوز به بک‌اند متصل نشده است.", "◇") { show("plans") }
    }
}
