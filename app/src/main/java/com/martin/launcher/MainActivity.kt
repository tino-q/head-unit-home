package com.martin.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.Collator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val preferences by lazy { getSharedPreferences("shortcuts", MODE_PRIVATE) }
    private val handler = Handler(Looper.getMainLooper())
    private var dialog: AlertDialog? = null

    private val ticker = object : Runnable {
        override fun run() {
            val now = Date()
            findViewById<TextView>(R.id.clock).text =
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
            findViewById<TextView>(R.id.date).text = date.replaceFirstChar { it.titlecase() }
            handler.postDelayed(this, 60_000 - System.currentTimeMillis() % 60_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.apps).setOnClickListener { showApps() }
        findViewById<View>(R.id.settings).setOnClickListener { showSettings() }
    }

    override fun onResume() {
        super.onResume()
        renderShortcuts()
        handler.removeCallbacks(ticker)
        ticker.run()
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    override fun onDestroy() {
        dialog?.dismiss()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dialog?.dismiss()
    }

    @Deprecated("Keep the home screen open on the stereo's Android version")
    override fun onBackPressed() {
        // Back must not reveal the previous launcher underneath this Home.
    }

    private fun renderShortcuts() {
        val row = findViewById<LinearLayout>(R.id.shortcuts)
        row.removeAllViews()
        repeat(4) { slot ->
            val saved = preferences.getString("slot_$slot", null)
            val component = saved?.let { ComponentName.unflattenFromString(it) }
            val info = component?.let {
                try {
                    packageManager.getActivityInfo(it, 0).takeIf { activity ->
                        activity.enabled && activity.applicationInfo.enabled
                    }
                } catch (_: PackageManager.NameNotFoundException) {
                    null
                }
            }
            val label = when {
                info != null -> info.loadLabel(packageManager).toString()
                saved != null -> getString(R.string.unavailable)
                else -> getString(R.string.choose_app)
            }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(12), dp(8), dp(12))
                setBackgroundResource(R.drawable.shortcut_background)
                isFocusable = true
                contentDescription = getString(R.string.shortcut_description, label)
                setOnClickListener {
                    if (component != null && info != null) {
                        launch(component)
                    } else {
                        showApps(slot)
                    }
                }
                setOnLongClickListener {
                    showApps(slot)
                    true
                }
            }
            card.addView(ImageView(this).apply {
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                if (info != null) {
                    setImageDrawable(info.loadIcon(packageManager))
                } else {
                    setImageResource(R.drawable.ic_add)
                }
            }, LinearLayout.LayoutParams(dp(44), dp(44)))
            card.addView(TextView(this).apply {
                text = label
                textSize = 17f
                gravity = Gravity.CENTER
                setTextColor(getColor(if (info == null) R.color.muted else R.color.text))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(30)).apply {
                topMargin = dp(8)
            })
            row.addView(card, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                if (slot > 0) {
                    marginStart = dp(12)
                }
            })
        }
    }

    private data class App(val component: ComponentName, val label: String)

    private fun showApps(slot: Int? = null) {
        val collator = Collator.getInstance()
        // MainUI in the stereo's UI02 firmware publishes Car Info and its other
        // menu entries with MYLAUNCHER instead of Android's standard category.
        val apps = listOf(Intent.CATEGORY_LAUNCHER, "android.intent.category.MYLAUNCHER")
            .flatMap { category ->
                packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0)
            }
            .filter { it.activityInfo.packageName != packageName && it.activityInfo.exported }
            .map { App(ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                it.loadLabel(packageManager).toString()) }
            .distinctBy { it.component }
            .sortedWith { first, second -> collator.compare(first.label, second.label) }

        val adapter = object : BaseAdapter() {
            override fun getCount() = apps.size
            override fun getItem(position: Int) = apps[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView as? LinearLayout ?: LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(24), dp(10), dp(24), dp(10))
                    minimumHeight = dp(64)
                    addView(ImageView(this@MainActivity), LinearLayout.LayoutParams(dp(40), dp(40)))
                    addView(TextView(this@MainActivity).apply {
                        textSize = 20f
                        setTextColor(getColor(R.color.text))
                        setTypeface(null, Typeface.NORMAL)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = dp(20)
                    })
                }
                val app = apps[position]
                (row.getChildAt(0) as ImageView).setImageDrawable(try {
                    packageManager.getActivityIcon(app.component)
                } catch (_: PackageManager.NameNotFoundException) {
                    packageManager.defaultActivityIcon
                })
                (row.getChildAt(1) as TextView).text = app.label
                return row
            }
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(if (slot == null) R.string.apps else R.string.choose_shortcut)
            .setAdapter(adapter) { _, position ->
                val app = apps[position]
                if (slot == null) {
                    launch(app.component)
                } else {
                    preferences.edit().putString("slot_$slot", app.component.flattenToString()).apply()
                    renderShortcuts()
                }
            }
            .setNegativeButton(R.string.cancel, null)
        if (slot != null && preferences.contains("slot_$slot")) {
            builder.setNeutralButton(R.string.remove_shortcut) { _, _ ->
                preferences.edit().remove("slot_$slot").apply()
                renderShortcuts()
            }
        }
        dialog?.dismiss()
        dialog = builder.show()
    }

    private fun showSettings() {
        dialog?.dismiss()
        dialog = AlertDialog.Builder(this)
            .setTitle(R.string.settings)
            .setItems(arrayOf(getString(R.string.default_home), getString(R.string.android_settings))) { _, which ->
                val intent = Intent(if (which == 0) Settings.ACTION_HOME_SETTINGS else Settings.ACTION_SETTINGS)
                try {
                    startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    open(Intent(Settings.ACTION_SETTINGS))
                } catch (_: SecurityException) {
                    showCannotOpen()
                }
            }
            .setPositiveButton(R.string.cancel, null)
            .create()
        dialog?.setView(TextView(this).apply {
            text = getString(R.string.shortcut_hint)
            textSize = 16f
            setPadding(dp(24), dp(16), dp(24), dp(16))
            setTextColor(getColor(R.color.muted))
        })
        dialog?.show()
    }

    private fun launch(component: ComponentName) {
        open(Intent.makeMainActivity(component).addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showCannotOpen()
            renderShortcuts()
        } catch (_: SecurityException) {
            showCannotOpen()
        }
    }

    private fun showCannotOpen() {
        Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
