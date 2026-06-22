package com.example.crabwalk

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var ipDisplay: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ipDisplay = findViewById(R.id.tv_current_ip)

        findViewById<Button>(R.id.btn_manual).setOnClickListener {
            startActivity(Intent(this, ManualActivity::class.java))
        }

        findViewById<Button>(R.id.btn_auto).setOnClickListener {
            startActivity(Intent(this, AutoActivity::class.java))
        }

        findViewById<Button>(R.id.btn_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh IP display whenever returning from settings
        ipDisplay.text = "Pico IP: ${UdpSender.getPicoIp(this)}"
    }
}