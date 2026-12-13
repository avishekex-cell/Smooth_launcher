package com.aqua.launcher

import android.app.Activity
import android.app.ActivityOptions
import android.content.*
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.LruCache
import android.view.*
import android.widget.*
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private class App(val label: String, val pkg: String, val intent: Intent)

    private val apps = ArrayList<App>()
    private val icons = LruCache<String, Drawable>(48)   // small cache = low RAM
    private lateinit var water: WaterDropView
    private lateinit var grid: GridView
    private lateinit var adapter: BaseAdapter
    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) = loadApps()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        val d = resources.displayMetrics.density
        requestMaxRefreshRate()

        water = WaterDropView(this)
        grid = GridView(this).apply {
            numColumns = 4
            verticalSpacing = (18 * d).toInt()
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            setPadding((8 * d).toInt(), (56 * d).toInt(), (8 * d).toInt(), (40 * d).toInt())
            clipToPadding = false
            setOnItemClickListener { _, v, pos, _ -> launch(v, apps[pos]) }
            setOnItemLongClickListener { _, _, pos, _ ->
                startActivity(Intent(Intent.ACTION_DELETE, android.net.Uri.parse("package:" + apps[pos].pkg)))
                true
            }
        }
        adapter = object : BaseAdapter() {
            override fun getCount() = apps.size
            override fun getItem(p: Int) = apps[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, cv: View?, parent: ViewGroup): View {
                val row = (cv as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                    addView(ImageView(context), LinearLayout.LayoutParams((50 * d).toInt(), (50 * d).toInt()))
                    addView(TextView(context).apply {
                        setTextColor(Color.WHITE); textSize = 11f; maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END; gravity = Gravity.CENTER
                        setShadowLayer(3f, 0f, 1f, 0xAA000000.toInt())
                    }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = (4 * d).toInt() })
                }
                val a = apps[p]
                (row.getChildAt(1) as TextView).text = a.label
                (row.getChildAt(0) as ImageView).setImageDrawable(
                    icons.get(a.pkg) ?: packageManager.getActivityIcon(a.intent).also { icons.put(a.pkg, it) })
                return row
            }
        }
        grid.adapter = adapter

        setContentView(FrameLayout(this).apply {
            addView(water, FrameLayout.LayoutParams(-1, -1))
            addView(grid, FrameLayout.LayoutParams(-1, -1))
        })
        registerReceiver(pkgReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        })
        loadApps()
    }

    /** Ask the system for the highest refresh rate the screen supports (90/120/144Hz...). */
    @Suppress("DEPRECATION")
    private fun requestMaxRefreshRate() {
        if (android.os.Build.VERSION.SDK_INT < 23) return
        val best = windowManager.defaultDisplay.supportedModes.maxByOrNull { it.refreshRate } ?: return
        window.attributes = window.attributes.apply {
            preferredDisplayModeId = best.modeId
            if (android.os.Build.VERSION.SDK_INT >= 21) preferredRefreshRate = best.refreshRate
        }
    }

    override fun onResume() { super.onResume(); requestMaxRefreshRate() }

    private fun loadApps() = thread {
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = packageManager.queryIntentActivities(q, 0).map {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(it.activityInfo.packageName, it.activityInfo.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            App(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, i)
        }.filter { it.pkg != packageName }.sortedBy { it.label.lowercase() }
        runOnUiThread { apps.clear(); apps.addAll(list); adapter.notifyDataSetChanged() }
    }

    private fun launch(v: View, a: App) {
        water.addDrop(v.left + v.width / 2f, v.top + v.height / 2f)
        startActivity(a.intent, ActivityOptions.makeScaleUpAnimation(v, 0, 0, v.width, v.height).toBundle())
    }

    override fun dispatchTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN) water.addDrop(e.x, e.y)
        return super.dispatchTouchEvent(e)
    }

    override fun onNewIntent(i: Intent?) { super.onNewIntent(i); grid.smoothScrollToPosition(0) }
    @Deprecated("Launcher ignores back") override fun onBackPressed() {}
    override fun onDestroy() { unregisterReceiver(pkgReceiver); super.onDestroy() }
}
