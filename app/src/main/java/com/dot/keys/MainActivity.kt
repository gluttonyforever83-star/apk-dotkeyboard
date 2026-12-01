package com.dot.keys

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        val sp = getSharedPreferences("dk", MODE_PRIVATE)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val red = 0xFFD71921.toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(48), dp(22), dp(28))
        }
        fun label(t: String) = TextView(this).apply {
            text = t.uppercase(); textSize = 12f; typeface = Typeface.MONOSPACE
            setTextColor(0xFF8A8A8A.toInt()); letterSpacing = .1f; setPadding(0, dp(22), 0, dp(8))
        }
        fun btn(t: String, primary: Boolean, f: () -> Unit) = TextView(this).apply {
            text = t; textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(26).toFloat()
                if (primary) setColor(red) else { setColor(0xFF111111.toInt()); setStroke(dp(1), 0xFF333333.toInt()) }
            }
            layoutParams = LinearLayout.LayoutParams(-1, dp(54)).apply { setMargins(0, dp(6), 0, dp(6)) }
            setOnClickListener { f() }
        }
        fun seek(l: String, key: String, min: Int, mx: Int, def: Int) {
            root.addView(label(l))
            root.addView(SeekBar(this).apply {
                max = mx - min; progress = sp.getInt(key, def) - min
                progressTintList = ColorStateList.valueOf(red)
                thumbTintList = ColorStateList.valueOf(red)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { sp.edit().putInt(key, p + min).apply() }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            })
        }
        val title = SpannableStringBuilder("DOT●KEYS").apply {
            setSpan(ForegroundColorSpan(red), 3, 4, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        root.addView(TextView(this).apply {
            text = title; textSize = 34f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setTextColor(Color.WHITE); letterSpacing = .06f
        })
        root.addView(label("Установка"))
        root.addView(btn("1. Включить клавиатуру", true) { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) })
        root.addView(btn("2. Сделать основной", false) {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        root.addView(label("Цвет акцента"))
        val row = LinearLayout(this)
        listOf(0xFFD71921, 0xFF2F6BFF, 0xFF00C37A, 0xFFFFB800, 0xFFB050FF, 0xFFFFFFFF).forEach { c ->
            row.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply { setMargins(0, 0, dp(12), 0) }
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(c.toInt()) }
                setOnClickListener {
                    sp.edit().putInt("ac", c.toInt()).apply()
                    Toast.makeText(this@MainActivity, "Цвет сохранён", Toast.LENGTH_SHORT).show()
                }
            })
        }
        root.addView(row)
        seek("Скругление клавиш", "kr", 0, 28, 14)
        seek("Высота клавиш", "kh", 40, 60, 48)
        root.addView(Switch(this).apply {
            text = "Вибрация"; textSize = 16f; setTextColor(Color.WHITE); setPadding(0, dp(18), 0, dp(10))
            isChecked = sp.getBoolean("vib", true)
            setOnCheckedChangeListener { _, v -> sp.edit().putBoolean("vib", v).apply() }
        })
        root.addView(label("Проверка"))
        root.addView(EditText(this).apply {
            hint = "Печатай здесь…"; setTextColor(Color.WHITE); setHintTextColor(0xFF666666.toInt())
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat(); setColor(0xFF111111.toInt()); setStroke(dp(1), 0xFF333333.toInt())
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        })
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(root) })
    }
}
