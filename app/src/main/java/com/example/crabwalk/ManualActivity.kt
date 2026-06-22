package com.example.crabwalk

import android.os.Bundle
import android.view.MotionEvent
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class ManualActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manual)

        // Movement buttons — send command on press, STOP on release
        setupHoldButton(R.id.btn_forward, "FORWARD")
        setupHoldButton(R.id.btn_backward, "BACKWARD")
        setupHoldButton(R.id.btn_left, "LEFT")
        setupHoldButton(R.id.btn_right, "RIGHT")

        findViewById<Button>(R.id.btn_stop).setOnClickListener {
            UdpSender.send(this, "STOP")
        }

        findViewById<Button>(R.id.btn_led_on).setOnClickListener {
            UdpSender.send(this, "ON")
        }

        findViewById<Button>(R.id.btn_led_off).setOnClickListener {
            UdpSender.send(this, "OFF")
        }
    }

    private fun setupHoldButton(buttonId: Int, command: String) {
        findViewById<Button>(buttonId).setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    UdpSender.send(this, command)
                    view.performClick()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    UdpSender.send(this, "STOP")
                    true
                }
                else -> false
            }
        }
    }
}