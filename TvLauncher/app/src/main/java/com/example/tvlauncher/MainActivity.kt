package com.example.tvlauncher

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.icu.text.DateFormat
import android.icu.util.ULocale
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Date

class MainActivity : Activity() {
    private lateinit var grid: GridLayout
    private lateinit var date: TextView
    private var lastFocused: String? = null

    private class App(val label: String, val image: Drawable, val component: ComponentName)

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(size: Float) = TextView(this).apply {
        textSize = size
        setTextColor(Color.WHITE)
    }

    private fun box(color: String) = GradientDrawable().apply {
        setColor(Color.parseColor(color))
        cornerRadius = dp(12).toFloat()
    }

    private fun focusable(v: View, normal: String, onClick: () -> Unit) {
        v.isFocusable = true
        v.background = box(normal)
        v.setOnClickListener { onClick() }
        v.setOnFocusChangeListener { _, has ->
            v.background = box(if (has) "#2A8C96" else normal)
            val s = if (has) 1.08f else 1f
            v.animate().scaleX(s).scaleY(s).setDuration(120).start()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#0E2233"))
            setPadding(dp(40), dp(24), dp(40), dp(24))
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val clock = TextClock(this).apply {
            textSize = 44f
            setTextColor(Color.WHITE)
            format12Hour = "HH:mm"
            format24Hour = "HH:mm"
        }
        date = text(18f).apply { setPadding(dp(20), 0, dp(20), 0) }
        val settings = text(18f).apply {
            text = "تنظیمات"
            setPadding(dp(24), dp(12), dp(24), dp(12))
        }
        focusable(settings, "#1B3A52") { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        header.addView(clock)
        header.addView(date, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(settings)

        grid = GridLayout(this).apply {
            clipChildren = false
            clipToPadding = false
            setPadding(dp(8), dp(16), dp(8), dp(16))
        }
        val scroll = ScrollView(this).apply { addView(grid) }
        root.addView(header)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        date.text = DateFormat.getInstanceForSkeleton(
            "EEEEdMMMM", ULocale("fa_IR@calendar=persian")
        ).format(Date())
        showApps()
    }

    private fun loadApps(): List<App> {
        val pm = packageManager
        return listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
            .flatMap { pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(it), 0) }
            .map { it.activityInfo }
            .filter { it.packageName != packageName }
            .distinctBy { it.packageName }
            .map {
                App(
                    it.loadLabel(pm).toString(),
                    it.loadBanner(pm) ?: it.loadIcon(pm),
                    ComponentName(it.packageName, it.name)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun showApps() {
        grid.removeAllViews()
        val margin = dp(10)
        val available = resources.displayMetrics.widthPixels - dp(96)
        val columns = maxOf(3, available / dp(170))
        grid.columnCount = columns
        val width = available / columns - margin * 2

        for (app in loadApps()) {
            val pkg = app.component.packageName
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            tile.addView(ImageView(this).apply {
                setImageDrawable(app.image)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(-1, width * 9 / 20))
            tile.addView(text(14f).apply {
                text = app.label
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            focusable(tile, "#163047") {
                lastFocused = pkg
                try {
                    startActivity(
                        Intent(Intent.ACTION_MAIN).setComponent(app.component)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (e: Exception) {
                    Toast.makeText(this, "این برنامه باز نشد", Toast.LENGTH_SHORT).show()
                }
            }
            tile.setOnLongClickListener {
                lastFocused = pkg
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                )
                true
            }
            grid.addView(tile, GridLayout.LayoutParams().apply {
                this.width = width
                setMargins(margin, margin, margin, margin)
            })
            if (pkg == lastFocused) tile.post { tile.requestFocus() }
        }
        if (lastFocused == null) grid.getChildAt(0)?.requestFocus()
    }

    // دکمه Back نباید از صفحه اصلی خارج شود
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {}
}
