package com.dot.keys

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.*
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class Clip(var t: String, var p: Boolean)

class DotKeyboardService : InputMethodService() {
    private val ru = listOf("йцукенгшщзх", "фывапролджэ", "ячсмитьбю")
    private val en = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    private val sym = listOf("1234567890", "@#₽_&-+()/", "*\"':;!?,.")
    private val alts = mapOf(
        "й" to listOf("1"), "ц" to listOf("2"), "у" to listOf("у\u0301", "ў", "3"), "к" to listOf("4"),
        "е" to listOf("ё", "ѣ", "е\u0301", "5"), "н" to listOf("6"), "г" to listOf("ґ", "7"),
        "ш" to listOf("8"), "щ" to listOf("9"), "з" to listOf("0"), "х" to listOf("ъ"), "ь" to listOf("ъ"),
        "и" to listOf("і", "и\u0301"), "а" to listOf("а\u0301"), "о" to listOf("о\u0301"),
        "я" to listOf("я\u0301"), "ю" to listOf("ю\u0301"), "э" to listOf("э\u0301"), "ы" to listOf("ы\u0301"),
        "q" to listOf("1"), "w" to listOf("2"), "e" to listOf("é", "è", "ê", "ë", "3"), "r" to listOf("4"),
        "t" to listOf("5"), "y" to listOf("6", "ý"), "u" to listOf("ú", "ù", "û", "ü", "7"),
        "i" to listOf("í", "ì", "î", "ï", "8"), "o" to listOf("ó", "ò", "ô", "ö", "õ", "9"),
        "p" to listOf("0"), "a" to listOf("á", "à", "â", "ä", "ã", "å"), "s" to listOf("ß", "š"),
        "c" to listOf("ç", "č"), "n" to listOf("ñ"), "z" to listOf("ž")
    )
    private val emojis = "😀😂🤣😊😍😘😎🤔😅😭😡🥳😴🤯🙄😇👍👎👏🙏💪👌🤝🔥✨💯❤🎉🎁⭐🌙☀🌈🍕🍔☕🍺⚽🎮🎧📱💻🚀🏠🚗📍⏰✅❌❓❗🔒🔑💡📌🐱🐶🦊🐼"
    private val emojiList: List<String> by lazy {
        val l = ArrayList<String>()
        var i = 0
        while (i < emojis.length) {
            val cp = emojis.codePointAt(i)
            l.add(String(Character.toChars(cp)))
            i += Character.charCount(cp)
        }
        l
    }
    private var lang = "ru"
    private var shift = 0
    private var panel = "keys"
    private val clips = ArrayList<Clip>()
    private lateinit var root: LinearLayout
    private val h = Handler(Looper.getMainLooper())

    private fun pr() = getSharedPreferences("dk", MODE_PRIVATE)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun accent() = pr().getInt("ac", 0xFFD71921.toInt())

    private fun loadClips() {
        clips.clear()
        try {
            val a = JSONArray(pr().getString("clips", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                clips.add(Clip(o.getString("t"), o.getBoolean("p")))
            }
        } catch (e: Exception) { }
    }

    private fun saveClips() {
        val a = JSONArray()
        clips.forEach { a.put(JSONObject().put("t", it.t).put("p", it.p)) }
        pr().edit().putString("clips", a.toString()).apply()
    }

    private fun addClip(t: String) {
        if (t.isBlank()) return
        val old = clips.firstOrNull { it.t == t }
        if (old != null) clips.remove(old)
        clips.add(0, Clip(t, old?.p ?: false))
        clips.sortByDescending { it.p }
        while (clips.size > 30) clips.removeAt(clips.size - 1)
        saveClips()
    }

    override fun onCreate() {
        super.onCreate()
        loadClips()
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        cm.addPrimaryClipChangedListener {
            val t = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
            if (!t.isNullOrBlank()) {
                addClip(t)
                if (panel == "clip" && ::root.isInitialized) render()
            }
        }
    }

    override fun onCreateInputView(): View {
        val r = dp(24).toFloat()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                setColor(0xFF111111.toInt())
            }
            setPadding(dp(4), dp(8), dp(4), dp(10))
        }
        render()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        panel = "keys"
        if (::root.isInitialized) render()
    }

    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

    private fun ib(t: String, on: Boolean, f: () -> Unit): TextView = TextView(this).apply {
        text = t; gravity = Gravity.CENTER; textSize = 16f; setTextColor(Color.WHITE)
        typeface = Typeface.MONOSPACE
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (on) accent() else 0xFF1B1B1B.toInt())
            setStroke(dp(1), 0xFF2A2A2A.toInt())
        }
        layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(dp(4), dp(2), dp(4), dp(6)) }
        setOnClickListener { f() }
    }

    private fun typed(t: String) {
        currentInputConnection?.commitText(t, 1)
        if (shift == 1) { shift = 0; render() }
    }

    private fun enter() {
        val opts = currentInputEditorInfo?.imeOptions ?: 0
        val a = opts and EditorInfo.IME_MASK_ACTION
        val noAction = opts and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0
        if (!noAction && a != EditorInfo.IME_ACTION_NONE && a != EditorInfo.IME_ACTION_UNSPECIFIED)
            currentInputConnection?.performEditorAction(a)
        else sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
    }

    private fun selText(): String {
        val ic = currentInputConnection ?: return ""
        val s = ic.getSelectedText(0)?.toString()
        if (!s.isNullOrBlank()) return s
        return ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString() ?: ""
    }

    private fun render() {
        root.removeAllViews()
        val bar = row()
        bar.addView(ib("⌨", panel == "keys") { panel = "keys"; render() })
        bar.addView(ib("☺", panel == "emoji") { panel = "emoji"; render() })
        bar.addView(ib("❏", panel == "clip") { panel = "clip"; render() })
        bar.addView(ib("⚙", false) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        })
        root.addView(bar)
        when (panel) {
            "emoji" -> emojiPanel()
            "clip" -> clipPanel()
            else -> keysPanel()
        }
    }

    private fun emojiPanel() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        emojiList.chunked(8).forEach { chunk ->
            val r = row()
            chunk.forEach { e ->
                r.addView(TextView(this).apply {
                    text = e; textSize = 24f; gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f)
                    setOnClickListener { currentInputConnection?.commitText(e, 1) }
                })
            }
            repeat(8 - chunk.size) { r.addView(View(this), LinearLayout.LayoutParams(0, dp(46), 1f)) }
            box.addView(r)
        }
        root.addView(ScrollView(this).apply { addView(box) }, LinearLayout.LayoutParams(-1, dp(230)))
    }

    private fun clipPanel() {
        val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val acts = row()
        fun act(t: String, f: () -> Unit) {
            acts.addView(TextView(this).apply {
                text = t; textSize = 13f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = dp(14).toFloat(); setColor(0xFF1B1B1B.toInt()); setStroke(dp(1), 0xFF2A2A2A.toInt())
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f).apply { setMargins(dp(3), dp(2), dp(3), dp(6)) }
                setOnClickListener { f() }
            })
        }
        act("Копировать") {
            val s = selText()
            if (s.isNotBlank()) { addClip(s); cm.setPrimaryClip(ClipData.newPlainText("dk", s)); render() }
        }
        act("Вставить") {
            val t = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
            if (!t.isNullOrBlank()) currentInputConnection?.commitText(t, 1)
        }
        act("Очистить") { clips.removeAll { !it.p }; saveClips(); render() }
        root.addView(acts)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (clips.isEmpty()) box.addView(TextView(this).apply {
            text = "История пуста. Скопируй текст, и он появится здесь."
            setTextColor(0xFF8A8A8A.toInt()); textSize = 13f; setPadding(dp(10), dp(10), dp(10), dp(10))
        })
        clips.toList().forEach { c ->
            val r = row().apply { gravity = Gravity.CENTER_VERTICAL }
            r.addView(TextView(this).apply {
                text = c.t; maxLines = 2; ellipsize = TextUtils.TruncateAt.END; textSize = 14f
                setTextColor(Color.WHITE); setPadding(dp(14), dp(10), dp(14), dp(10))
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat(); setColor(0xFF1B1B1B.toInt()); setStroke(dp(1), 0xFF2A2A2A.toInt())
                }
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
                setOnClickListener { currentInputConnection?.commitText(c.t, 1) }
            })
            r.addView(ib(if (c.p) "★" else "☆", c.p) { c.p = !c.p; clips.sortByDescending { it.p }; saveClips(); render() })
            r.addView(ib("✕", false) { clips.remove(c); saveClips(); render() })
            box.addView(r)
        }
        root.addView(ScrollView(this).apply { addView(box) }, LinearLayout.LayoutParams(-1, dp(180)))
    }

    private fun keysPanel() {
        val rows = when (lang) { "sym" -> sym; "en" -> en; else -> ru }
        rows.forEachIndexed { i, r ->
            val row = row()
            if (i == 2 && lang != "sym")
                row.addView(key(if (shift == 2) "⇪" else "⇧", 1.5f, on = shift > 0) { shift = (shift + 1) % 3; render() })
            r.forEach { c ->
                val s = c.toString()
                val up = shift > 0
                val al = (alts[s] ?: emptyList()).map { if (up) it.uppercase() else it }
                row.addView(key(if (up) s.uppercase() else s, 1f, al, pv = true) { typed(it) })
            }
            if (i == 2) row.addView(key("⌫", 1.5f, rep = true) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) })
            root.addView(row)
        }
        val last = row()
        last.addView(key(if (lang == "sym") "ABC" else "?123", 1.5f) { lang = if (lang == "sym") "ru" else "sym"; render() })
        last.addView(key(",", 1f) { typed(",") })
        last.addView(key(if (lang == "en") "EN" else "RU", 1.5f) { lang = if (lang == "ru") "en" else "ru"; render() })
        last.addView(key(" ", 5f) { typed(" ") })
        last.addView(key(".", 1f, listOf("…", "!", "?", ":", ";", "-")) { typed(it) })
        last.addView(key("↵", 1.6f, isAccent = true) { enter() })
        root.addView(last)
    }

    private fun key(
        label: String, w: Float, al: List<String> = emptyList(), rep: Boolean = false,
        isAccent: Boolean = false, on: Boolean = false, pv: Boolean = false, act: (String) -> Unit
    ): TextView {
        val rad = pr().getInt("kr", 14)
        val kh = pr().getInt("kh", 48)
        val tv = TextView(this).apply {
            text = label; gravity = Gravity.CENTER; textSize = 18f; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(kh), w).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) }
        }
        fun bg(pressed: Boolean) {
            tv.background = GradientDrawable().apply {
                cornerRadius = dp(rad).toFloat()
                setColor(when {
                    pressed || isAccent -> accent()
                    on -> 0xFF555555.toInt()
                    w > 1.4f && w < 2f -> 0xFF2A2A2A.toInt()
                    else -> 0xFF1B1B1B.toInt()
                })
            }
        }
        bg(false)
        var popup: PopupWindow? = null
        var prev: PopupWindow? = null
        var open = false
        var sel = 0
        var rr: Runnable? = null
        val longRun = Runnable {
            if (al.isNotEmpty()) {
                prev?.dismiss(); prev = null
                open = true; popup = showAlts(tv, al); hl(popup!!, 0)
            }
        }
        tv.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    bg(true)
                    if (pr().getBoolean("vib", true)) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    sel = 0; open = false
                    if (pv || al.isNotEmpty()) prev = showPreview(tv, label)
                    if (rep) {
                        act("")
                        rr = object : Runnable { override fun run() { act(""); h.postDelayed(this, 55) } }
                        h.postDelayed(rr!!, 400)
                    } else h.postDelayed(longRun, 300)
                }
                MotionEvent.ACTION_MOVE -> {
                    val pw = popup
                    if (open && pw != null) {
                        val i = pick(pw, e.rawX, e.rawY)
                        if (i >= 0) { sel = i; hl(pw, i) }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    bg(false)
                    h.removeCallbacks(longRun)
                    rr?.let { h.removeCallbacks(it) }
                    prev?.dismiss(); prev = null
                    popup?.dismiss(); popup = null
                    if (e.actionMasked == MotionEvent.ACTION_UP && !rep) act(if (open) al[sel] else label)
                    open = false
                }
            }
            true
        }
        return tv
    }

    private fun showPreview(anchor: View, t: String): PopupWindow {
        val w = maxOf(anchor.width + dp(12), dp(56))
        val hh = dp(62)
        val box = TextView(this).apply {
            text = t; textSize = 28f; gravity = Gravity.CENTER; setTextColor(Color.BLACK)
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat(); setColor(Color.WHITE); setStroke(dp(2), accent())
            }
            scaleX = .6f; scaleY = .6f
            animate().scaleX(1f).scaleY(1f).setDuration(100).start()
        }
        val pw = PopupWindow(box, w, hh, false)
        pw.isTouchable = false
        pw.isClippingEnabled = false
        val loc = IntArray(2)
        anchor.getLocationOnScreen(loc)
        pw.showAtLocation(anchor, Gravity.NO_GRAVITY, loc[0] + anchor.width / 2 - w / 2, loc[1] - hh - dp(6))
        return pw
    }

    private fun showAlts(anchor: View, al: List<String>): PopupWindow {
        val box = LinearLayout(this).apply {
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat(); setColor(0xFF262626.toInt()); setStroke(dp(2), accent())
            }
        }
        al.forEach { a ->
            box.addView(TextView(this).apply {
                text = a; textSize = 22f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(46))
            })
        }
        val pw = PopupWindow(box, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false)
        pw.isTouchable = false
        pw.isClippingEnabled = false
        val loc = IntArray(2)
        anchor.getLocationOnScreen(loc)
        val width = dp(42) * al.size + dp(12)
        val x = (loc[0] + anchor.width / 2 - width / 2).coerceIn(0, resources.displayMetrics.widthPixels - width)
        pw.showAtLocation(anchor, Gravity.NO_GRAVITY, x, loc[1] - dp(66))
        return pw
    }

    private fun pick(pw: PopupWindow, x: Float, y: Float): Int {
        val box = pw.contentView as LinearLayout
        val loc = IntArray(2)
        for (i in 0 until box.childCount) {
            box.getChildAt(i).getLocationOnScreen(loc)
            if (x >= loc[0] && x <= loc[0] + dp(42) && y >= loc[1] - dp(40) && y <= loc[1] + dp(46)) return i
        }
        return -1
    }

    private fun hl(pw: PopupWindow, sel: Int) {
        val box = pw.contentView as LinearLayout
        for (i in 0 until box.childCount) {
            box.getChildAt(i).background = if (i == sel) GradientDrawable().apply {
                cornerRadius = dp(12).toFloat(); setColor(accent())
            } else null
        }
    }
}
