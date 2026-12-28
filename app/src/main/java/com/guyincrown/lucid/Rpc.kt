package com.guyincrown.lucid

import android.content.Context
import android.os.Handler
import android.os.Looper

object Rpc {
    init { System.loadLibrary("discord_partner_sdk"); System.loadLibrary("lucid") }
    private external fun init(appId: Long, now: Long, saved: String)
    external fun login()
    private external fun set(details: String, state: String, image: String)
    private external fun tick(): String
    private external fun token(): String

    var status = ""; private set
    private var running = false

    fun start(c: Context) {
        if (running) return
        running = true
        val prefs = c.applicationContext.getSharedPreferences("lucid", 0)
        init(BuildConfig.APP_ID, System.currentTimeMillis(), prefs.getString("token", "")!!)
        val h = Handler(Looper.getMainLooper())
        h.post(object : Runnable {
            override fun run() {
                status = tick()
                val t = token()
                if (t != prefs.getString("token", "")) prefs.edit().putString("token", t).apply()
                h.postDelayed(this, 100)
            }
        })
    }

    fun show(image: String, details: String, state: String) = set(details, state, BuildConfig.IMAGES + image + ".png")
}
