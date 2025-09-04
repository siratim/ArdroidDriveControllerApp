package com.example.bluetoothcarcontroller.adapters

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.bluetoothcarcontroller.R

class BluetoothDeviceAdapter(
    private val onDeviceClickListener: OnDeviceClickListener
) : RecyclerView.Adapter<BluetoothDeviceAdapter.DeviceViewHolder>() {

    interface OnDeviceClickListener {
        fun onDeviceClick(device: BluetoothDevice, isPaired: Boolean)
    }

    private var devices = listOf<BluetoothDevice>()
    private var pairedDevices = setOf<BluetoothDevice>()

    fun updateDevices(newDevices: List<BluetoothDevice>, paired: Set<BluetoothDevice>) {
        devices = newDevices.sortedWith(compareBy<BluetoothDevice> { !paired.contains(it) }
            .thenBy { it.name ?: "Unknown" })
        pairedDevices = paired
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_bluetooth_device, parent, false)
        return DeviceViewHolder(view)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        val device = devices[position]
        val isPaired = pairedDevices.contains(device)
        holder.bind(device, isPaired, onDeviceClickListener)
    }

    override fun getItemCount(): Int = devices.size

    class DeviceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val deviceIcon: ImageView = itemView.findViewById(R.id.deviceIcon)
        private val deviceName: TextView = itemView.findViewById(R.id.deviceName)
        private val deviceAddress: TextView = itemView.findViewById(R.id.deviceAddress)
        private val deviceStatus: TextView = itemView.findViewById(R.id.deviceStatus)
        private val connectButton: View = itemView.findViewById(R.id.connectButton)

        fun bind(
            device: BluetoothDevice,
            isPaired: Boolean,
            clickListener: OnDeviceClickListener
        ) {
            // Check permission before accessing device properties
            if (ActivityCompat.checkSelfPermission(
                    itemView.context,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED) {
                deviceName.text = "Permission required"
                deviceAddress.text = ""
                return
            }

            // Set device name
            deviceName.text = device.name ?: "Unknown Device"

            // Set device address
            deviceAddress.text = device.address

            // Set device icon and status based on type and pairing
            if (isPaired) {
                deviceIcon.setImageResource(R.drawable.ic_bluetooth_connected)
                deviceStatus.text = "✅ Paired"
                deviceStatus.setTextColor(
                    ContextCompat.getColor(itemView.context, android.R.color.holo_green_dark)
                )
            } else {
                deviceIcon.setImageResource(R.drawable.ic_bluetooth)
                deviceStatus.text = "🔍 Discovered"
                deviceStatus.setTextColor(
                    ContextCompat.getColor(itemView.context, android.R.color.holo_orange_dark)
                )
            }

            // Set device type icon based on device class
            when (device.bluetoothClass?.majorDeviceClass) {
                android.bluetooth.BluetoothClass.Device.Major.PHONE -> {
                    deviceIcon.setImageResource(R.drawable.ic_phone)
                }
                android.bluetooth.BluetoothClass.Device.Major.COMPUTER -> {
                    deviceIcon.setImageResource(R.drawable.ic_computer)
                }
                android.bluetooth.BluetoothClass.Device.Major.AUDIO_VIDEO -> {
                    deviceIcon.setImageResource(R.drawable.ic_headphones)
                }
                else -> {
                    // Keep the bluetooth icon for unknown devices
                }
            }

            // Highlight HC-05/HC-06 modules
            val deviceNameLower = (device.name ?: "").lowercase()
            if (deviceNameLower.contains("hc-05") ||
                deviceNameLower.contains("hc-06") ||
                deviceNameLower.contains("arduino") ||
                deviceNameLower.contains("esp32")) {

                deviceIcon.setImageResource(R.drawable.ic_microchip)
                deviceStatus.text = if (isPaired) "🎯 Arduino Module (Paired)" else "🎯 Arduino Module"
                deviceStatus.setTextColor(
                    ContextCompat.getColor(itemView.context, android.R.color.holo_blue_dark)
                )

                // Highlight the entire item
                itemView.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, android.R.color.background_light)
                )
            } else {
                itemView.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, android.R.color.transparent)
                )
            }

            // Set click listener
            itemView.setOnClickListener {
                clickListener.onDeviceClick(device, isPaired)
            }

            connectButton.setOnClickListener {
                clickListener.onDeviceClick(device, isPaired)
            }
        }
    }
}