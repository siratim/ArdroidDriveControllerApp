package com.example.bluetoothcarcontroller.utils

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.core.app.ActivityCompat
import java.io.IOException
import java.io.OutputStream
import java.util.*

class BluetoothManager(private val context: Context) {

    interface BluetoothListener {
        fun onBluetoothConnected(device: BluetoothDevice)
        fun onBluetoothDisconnected()
        fun onBluetoothError(error: String)
    }

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var bluetoothListener: BluetoothListener? = null
    private var connectedDevice: BluetoothDevice? = null
    private var isConnecting = false

    private val handler = Handler(Looper.getMainLooper())

    // HC-05/HC-06 UUID
    private val UUID_HC05 = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    init {
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
    }

    fun setBluetoothListener(listener: BluetoothListener) {
        this.bluetoothListener = listener
    }

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    fun isConnected(): Boolean = bluetoothSocket?.isConnected == true

    fun getConnectedDevice(): BluetoothDevice? = connectedDevice

    fun getPairedDevices(): Set<BluetoothDevice>? {
        return if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED) {
            bluetoothAdapter?.bondedDevices
        } else {
            null
        }
    }

    fun connectToDevice(device: BluetoothDevice) {
        if (isConnecting) return

        Thread {
            try {
                isConnecting = true
                disconnect() // Disconnect any existing connection

                if (ActivityCompat.checkSelfPermission(
                        context,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED) {
                    handler.post {
                        bluetoothListener?.onBluetoothError("Bluetooth permission not granted")
                    }
                    return@Thread
                }

                bluetoothSocket = device.createRfcommSocketToServiceRecord(UUID_HC05)
                bluetoothSocket?.let { socket ->
                    // Cancel discovery to improve connection performance
                    bluetoothAdapter?.cancelDiscovery()

                    socket.connect()
                    outputStream = socket.outputStream
                    connectedDevice = device

                    handler.post {
                        bluetoothListener?.onBluetoothConnected(device)
                    }

                    // Save last connected device
                    val prefs = context.getSharedPreferences("bluetooth_prefs", Context.MODE_PRIVATE)
                    prefs.edit()
                        .putString("last_device_address", device.address)
                        .putString("last_device_name", device.name)
                        .apply()
                }

            } catch (e: IOException) {
                handler.post {
                    bluetoothListener?.onBluetoothError("Connection failed: ${e.message}")
                }
                disconnect()
            } finally {
                isConnecting = false
            }
        }.start()
    }

    fun connectToLastDevice(): Boolean {
        val prefs = context.getSharedPreferences("bluetooth_prefs", Context.MODE_PRIVATE)
        val lastDeviceAddress = prefs.getString("last_device_address", null)

        return if (lastDeviceAddress != null) {
            val device = bluetoothAdapter?.getRemoteDevice(lastDeviceAddress)
            device?.let {
                connectToDevice(it)
                true
            } ?: false
        } else {
            false
        }
    }

    fun getLastConnectedDevice(): Pair<String?, String?> {
        try {
            val prefs = context.getSharedPreferences("bluetooth_prefs", Context.MODE_PRIVATE)
            val address = prefs.getString("last_device_address", null)
            val name = prefs.getString("last_device_name", null)
            return Pair(address, name)
        } catch (e: Exception) {
            e.printStackTrace()
            return Pair(null, null)
        }
    }

    fun sendData(data: String) {
        try {
            outputStream?.write(data.toByteArray())
            outputStream?.flush()
        } catch (e: IOException) {
            handler.post {
                bluetoothListener?.onBluetoothError("Failed to send data: ${e.message}")
                bluetoothListener?.onBluetoothDisconnected()
            }
            disconnect()
        }
    }

    fun disconnect() {
        try {
            outputStream?.close()
            bluetoothSocket?.close()
        } catch (e: IOException) {
            // Ignore close errors
        } finally {
            outputStream = null
            bluetoothSocket = null
            connectedDevice = null

            handler.post {
                bluetoothListener?.onBluetoothDisconnected()
            }
        }
    }

    fun startAutoReconnect() {
        if (!isConnected() && !isConnecting) {
            connectToLastDevice()
        }

        // Schedule next reconnection attempt
        handler.postDelayed({
            if (!isConnected() && !isConnecting) {
                startAutoReconnect()
            }
        }, 5000) // Try every 5 seconds
    }

    fun stopAutoReconnect() {
        handler.removeCallbacksAndMessages(null)
    }
}