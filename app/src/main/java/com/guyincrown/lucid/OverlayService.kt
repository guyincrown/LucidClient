package com.guyincrown.lucid

import android.app.*
import android.content.*
import android.graphics.*
import android.net.TrafficStats
import android.os.*
import android.view.*
import android.view.animation.OvershootInterpolator
import android.widget.*
import java.net.*
import java.nio.ByteBuffer
import kotlin.concurrent.thread
import kotlin.math.abs

class OverlayService : Service() {
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val prefs by lazy { getSharedPreferences("lucid", 0) }
    private val views = mutableListOf<View>()
    private val main = Handler(Looper.getMainLooper())
    private val rows = LinkedHashMap<String, TextView>()
    private var lastBytes = 0L
    private var seconds = 0
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("hud", "Lucid HUD", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "hud")
            .setSmallIcon(R.drawable.logo).setContentTitle("Lucid Client is running").build())
        Rpc.start(this)

        val hud = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val cross = TextView(this).apply { text = "+"; textSize = 28f; setTextColor(Color.WHITE) }
        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = Slab(DEEP)
            setPadding(32, 32, 32, 32); visibility = View.GONE
        }
        menu.addView(TextView(this).apply {
            text = "Lucid Client"; textSize = 20f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER; setPadding(0, 0, 0, 16)
        })
        val grid = GridLayout(this).apply { columnCount = 3 }
        menu.addView(grid)
        for (name in listOf("Clock", "Session", "Battery", "Memory", "Ping", "Network", "Crosshair")) {
            val target = if (name == "Crosshair") cross else TextView(this).apply {
                textSize = 14f; setTextColor(Color.WHITE); setShadowLayer(4f, 2f, 2f, Color.BLACK)
                rows[name] = this; hud.addView(this)
            }
            var on = prefs.getBoolean(name, name != "Crosshair")
            target.visibility = if (on) View.VISIBLE else View.GONE
            grid.addView(slab(this, name, if (on) PURPLE else Color.DKGRAY) { tile ->
                on = !on
                prefs.edit().putBoolean(name, on).apply()
                target.visibility = if (on) View.VISIBLE else View.GONE
                tile.background = Slab(if (on) PURPLE else Color.DKGRAY)
                Rpc.show("modules", "Editing modules", "$name turned ${if (on) "on" else "off"}")
            }, GridLayout.LayoutParams().apply { width = 300; height = 150; setMargins(10, 10, 10, 10) })
        }
        val button = ImageView(this).apply { setImageResource(R.drawable.logo_round) }

        add(hud, 40, 220)
        add(cross, 0, 0, gravity = Gravity.CENTER, touch = false)
        val menuPos = add(menu, 0, 0, gravity = Gravity.CENTER)
        val buttonPos = add(button, 20, 40, size = 120)
        drag(hud, hud.layoutParams as WindowManager.LayoutParams) {}
        drag(button, buttonPos) {
            if (menu.visibility == View.GONE) {
                menu.visibility = View.VISIBLE; menu.alpha = 0f; menu.scaleX = 0.8f; menu.scaleY = 0.8f
                menu.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(OvershootInterpolator()).start()
                button.animate().rotationBy(360f).setDuration(350).start()
                Rpc.show("modules", "Editing modules", "Click GUI open")
            } else {
                menu.animate().alpha(0f).scaleX(0.8f).scaleY(0.8f).setDuration(150).withEndAction { menu.visibility = View.GONE }.start()
                Rpc.show("playing", "Playing Minecraft Bedrock", "With Lucid HUD")
            }
        }
        main.post(refresh)
    }

    private val refresh = object : Runnable {
        override fun run() {
            rows["Clock"]?.text = android.text.format.DateFormat.format("h:mm a", System.currentTimeMillis())
            rows["Session"]?.text = "Session %d:%02d".format(seconds / 60, seconds % 60)
            val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (i != null) rows["Battery"]?.text =
                "Battery ${i.getIntExtra("level", 0) * 100 / i.getIntExtra("scale", 100)}%"
            val mem = ActivityManager.MemoryInfo()
            (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mem)
            rows["Memory"]?.text = "Free RAM ${mem.availMem / 1048576} MB"
            val bytes = TrafficStats.getTotalRxBytes()
            if (lastBytes > 0) rows["Network"]?.text = "Down ${(bytes - lastBytes) / 2048} KB/s"
            lastBytes = bytes
            thread { val p = ping(); main.post { rows["Ping"]?.text = p } }
            seconds += 2
            main.postDelayed(this, 2000)
        }
    }

    /** RakNet unconnected ping, the same one the server list uses. */
    private fun ping(): String = try {
        DatagramSocket().use { s ->
            s.soTimeout = 1500
            val magic = "00ffff00fefefefefdfdfdfd12345678".chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            val out = ByteBuffer.allocate(33).put(1.toByte()).putLong(seconds.toLong()).put(magic).putLong(7L).array()
            val host = InetAddress.getByName(prefs.getString("server", "play.cubecraft.net"))
            val t = System.nanoTime()
            s.send(DatagramPacket(out, out.size, host, 19132))
            s.receive(DatagramPacket(ByteArray(2048), 2048))
            "Ping ${(System.nanoTime() - t) / 1000000} ms"
        }
    } catch (e: Exception) { "Ping unavailable" }

    private fun add(v: View, px: Int, py: Int, size: Int = -2, gravity: Int = Gravity.TOP or Gravity.START, touch: Boolean = true): WindowManager.LayoutParams {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (!touch) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        val p = WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT)
        p.gravity = gravity; p.x = px; p.y = py
        if (!touch) p.alpha = 0.8f
        wm.addView(v, p); views.add(v)
        return p
    }

    private fun drag(v: View, p: WindowManager.LayoutParams, tap: () -> Unit) {
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0
        v.setOnTouchListener { _, e ->
            val dx = e.rawX - sx; val dy = e.rawY - sy
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = p.x; oy = p.y }
                MotionEvent.ACTION_MOVE -> { p.x = ox + dx.toInt(); p.y = oy + dy.toInt(); wm.updateViewLayout(v, p) }
                MotionEvent.ACTION_UP -> if (abs(dx) < 12 && abs(dy) < 12) tap()
            }
            true
        }
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        views.forEach { wm.removeView(it) }
        Rpc.show("launcher", "In the launcher", "HUD closed")
        super.onDestroy()
    }
}
