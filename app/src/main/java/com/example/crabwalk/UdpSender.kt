package com.example.crabwalk

import android.content.Context
import android.util.Log
import androidx.preference.PreferenceManager
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

object UdpSender {
    const val PICO_PORT = 5005
    const val DEFAULT_IP = "192.168.137.244"

    private const val PREF_KEY_IP = "pico_ip"
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    fun getPicoIp(context: Context): String {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        return prefs.getString(PREF_KEY_IP, DEFAULT_IP) ?: DEFAULT_IP
    }

    fun setPicoIp(context: Context, ip: String) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit().putString(PREF_KEY_IP, ip).apply()
        Log.d("RobotControl", "Pico IP saved: $ip")
    }

    fun send(context: Context, command: String) {
        val ip = getPicoIp(context)
        executor.execute {
            try {
                val socket = DatagramSocket()
                val message = command.toByteArray()
                val address = InetAddress.getByName(ip)
                val packet = DatagramPacket(message, message.size, address, PICO_PORT)
                socket.send(packet)
                socket.close()
                Log.d("RobotControl", "UDP Sent to $ip: $command")
            } catch (e: Exception) {
                Log.e("RobotControl", "UDP Error: ${e.message}")
            }
        }
    }
}