package com.example.crabwalk

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val ipInput = findViewById<EditText>(R.id.et_pico_ip)
        val saveBtn = findViewById<Button>(R.id.btn_save_ip)
        val testBtn = findViewById<Button>(R.id.btn_test_connection)

        // Load current saved IP into the field
        ipInput.setText(UdpSender.getPicoIp(this))

        saveBtn.setOnClickListener {
            val newIp = ipInput.text.toString().trim()

            if (!isValidIp(newIp)) {
                Toast.makeText(this, "Invalid IP address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            UdpSender.setPicoIp(this, newIp)
            Toast.makeText(this, "Saved: $newIp", Toast.LENGTH_SHORT).show()
            finish()
        }

        testBtn.setOnClickListener {
            // Save the current input first, then send a test packet
            val ip = ipInput.text.toString().trim()
            if (!isValidIp(ip)) {
                Toast.makeText(this, "Invalid IP address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            UdpSender.setPicoIp(this, ip)
            UdpSender.send(this, "ON")
            Toast.makeText(this, "Test packet sent to $ip", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isValidIp(ip: String): Boolean {
        // Basic IPv4 sanity check: 4 numbers 0-255 separated by dots
        val parts = ip.split(".")
        if (parts.size != 4) return false
        return parts.all { part ->
            part.toIntOrNull()?.let { it in 0..255 } == true
        }
    }
}