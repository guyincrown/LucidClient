package com.guyincrown.lucid

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            setBackgroundColor(Color.parseColor("#2A0E52"))
        }
        root.addView(ImageView(this).apply { setImageResource(R.drawable.logo) }, 420, 420)
        root.addView(TextView(this).apply {
            text = "Lucid Client"; textSize = 28f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); setPadding(0, 32, 0, 48)
        })
        com.discord.socialsdk.DiscordSocialSdkInit.setEngineActivity(this)
        Rpc.start(this)
        val server = EditText(this).apply {
            setText(getSharedPreferences("lucid", 0).getString("server", "play.cubecraft.net"))
            setTextColor(Color.WHITE); hint = "Server for ping"
        }
        val status = TextView(this).apply { setTextColor(Color.LTGRAY); setPadding(0, 32, 0, 0) }
        root.addView(slab(this, "Play Minecraft", PURPLE) {
            getSharedPreferences("lucid", 0).edit().putString("server", server.text.toString().trim()).apply()
            play()
        })
        root.addView(slab(this, "Connect Discord", Color.parseColor("#5865F2")) { Rpc.login() })
        root.addView(slab(this, "Close overlay", Color.parseColor("#52307A")) {
            stopService(Intent(this, OverlayService::class.java))
        })
        root.addView(server, -1, -2)
        root.addView(status)
        status.post(object : Runnable {
            override fun run() { status.text = Rpc.status; status.postDelayed(this, 500) }
        })
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        Rpc.show("launcher", "In the launcher", "Getting ready")
    }

    private fun play() {
        val game = packageManager.getLaunchIntentForPackage("com.mojang.minecraftpe")
        if (game == null) return toast("Install Minecraft from Google Play first")
        if (!Settings.canDrawOverlays(this)) {
            toast("Allow 'Display over other apps', then tap Play again")
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        startForegroundService(Intent(this, OverlayService::class.java))
        startActivity(game)
        Rpc.show("playing", "Playing Minecraft Bedrock", "With Lucid HUD")
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
