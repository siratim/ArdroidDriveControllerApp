package com.example.bluetoothcarcontroller.fragments

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bluetoothcarcontroller.MainActivity
import com.example.bluetoothcarcontroller.adapters.BluetoothDeviceAdapter
import com.example.bluetoothcarcontroller.databinding.FragmentBluetoothConnectionBinding
import com.example.bluetoothcarcontroller.utils.BluetoothManager

class BluetoothConnectionFragment : Fragment(), BluetoothDeviceAdapter.OnDeviceClickListener {

    private var _binding: FragmentBluetoothConnectionBinding? = null
    private val binding get() = _binding!!

    private lateinit var bluetoothManager: BluetoothManager
    private lateinit var deviceAdapter: BluetoothDeviceAdapter

    private val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
    private val discoveredDevices = mutableSetOf<BluetoothDevice>()

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? =
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    device?.let {
                        discoveredDevices.add(it)
                        updateDeviceList()
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    binding.btnScanDevices.text = "🔍 Scan for Devices"
                    binding.btnScanDevices.isEnabled = true
                    binding.scanningIndicator.visibility = View.GONE
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    updateBluetoothStatus()
                }
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBluetoothConnectionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bluetoothManager = BluetoothManager(requireContext())
        setupRecyclerView()
        setupControls()
        updateBluetoothStatus()
        showLastConnectedDevice()
        loadPairedDevices()
        registerBluetoothReceiver()
    }

    private fun setupRecyclerView() {
        deviceAdapter = BluetoothDeviceAdapter(this)
        binding.devicesRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = deviceAdapter
        }
    }

    private fun setupControls() {
        binding.btnEnableBluetooth.setOnClickListener {
            if (!bluetoothAdapter.isEnabled) {
                val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                startActivityForResult(enableBtIntent, 1001)
            }
        }

        binding.btnScanDevices.setOnClickListener {
            startDeviceDiscovery()
        }

        binding.btnRefresh.setOnClickListener {
            loadPairedDevices()
        }

        binding.btnConnectLast.setOnClickListener {
            connectToLastDevice()
        }
    }

    private fun updateBluetoothStatus() {
        if (bluetoothAdapter == null) {
            binding.bluetoothStatus.text = "❌ Bluetooth not supported"
            binding.bluetoothStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
            binding.btnEnableBluetooth.isEnabled = false
            binding.btnScanDevices.isEnabled = false
            return
        }

        if (bluetoothAdapter.isEnabled) {
            binding.bluetoothStatus.text = "✅ Bluetooth enabled"
            binding.bluetoothStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark))
            binding.btnEnableBluetooth.visibility = View.GONE
            binding.btnScanDevices.isEnabled = true
            binding.btnRefresh.isEnabled = true
        } else {
            binding.bluetoothStatus.text = "❌ Bluetooth disabled"
            binding.bluetoothStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
            binding.btnEnableBluetooth.visibility = View.VISIBLE
            binding.btnScanDevices.isEnabled = false
            binding.btnRefresh.isEnabled = false
        }

        // Update connection status
        if (bluetoothManager.isConnected()) {
            val connectedDevice = bluetoothManager.getConnectedDevice()
            binding.connectionStatus.text = "🟢 Connected to: ${connectedDevice?.name ?: "Unknown"}"
            binding.connectionStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark))
        } else {
            binding.connectionStatus.text = "🔴 Not connected"
            binding.connectionStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
        }
    }

    private fun showLastConnectedDevice() {
        val (address, name) = bluetoothManager.getLastConnectedDevice()

        if (address != null && name != null) {
            binding.lastDeviceInfo.text = "Last connected: $name\n($address)"
            binding.lastDeviceInfo.visibility = View.VISIBLE
            binding.btnConnectLast.visibility = View.VISIBLE
            binding.btnConnectLast.text = "🔗 Connect to $name"
        } else {
            binding.lastDeviceInfo.visibility = View.GONE
            binding.btnConnectLast.visibility = View.GONE
        }
    }

    private fun loadPairedDevices() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            binding.deviceListTitle.text = "❌ Bluetooth permission required"
            return
        }

        val pairedDevices = bluetoothAdapter.bondedDevices ?: emptySet()
        val allDevices = (pairedDevices + discoveredDevices).toList()

        if (allDevices.isEmpty()) {
            binding.deviceListTitle.text = "📱 No devices found"
            binding.emptyDeviceMessage.visibility = View.VISIBLE
            // Note: emptyDeviceMessage is a LinearLayout, text is set in XML
        } else {
            binding.deviceListTitle.text = "📱 Available Devices (${allDevices.size})"
            binding.emptyDeviceMessage.visibility = View.GONE
            deviceAdapter.updateDevices(allDevices, pairedDevices)
        }
    }

    private fun startDeviceDiscovery() {
        try {
            if (!isAdded || _binding == null) return
            
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_SCAN)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(),
                    arrayOf(Manifest.permission.BLUETOOTH_SCAN), 1003)
                return
            }

            discoveredDevices.clear()

            if (bluetoothAdapter.isDiscovering) {
                bluetoothAdapter.cancelDiscovery()
            }

            bluetoothAdapter.startDiscovery()

            binding.btnScanDevices.text = "⏳ Scanning..."
            binding.btnScanDevices.isEnabled = false
            binding.scanningIndicator.visibility = View.VISIBLE
            binding.scanningIndicator.text = "🔍 Scanning for devices..."

            // Auto-stop scanning after 30 seconds
            binding.root.postDelayed({
                try {
                    if (bluetoothAdapter.isDiscovering) {
                        bluetoothAdapter.cancelDiscovery()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, 30000)
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(requireContext(), "Error starting discovery: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun connectToLastDevice() {
        binding.btnConnectLast.text = "⏳ Connecting..."
        binding.btnConnectLast.isEnabled = false

        val success = bluetoothManager.connectToLastDevice()
        if (!success) {
            binding.btnConnectLast.text = "❌ Connection failed"
            binding.btnConnectLast.postDelayed({
                showLastConnectedDevice()
                binding.btnConnectLast.isEnabled = true
            }, 2000)
        }
    }

    private fun registerBluetoothReceiver() {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        requireContext().registerReceiver(bluetoothReceiver, filter)
    }

    private fun updateDeviceList() {
        try {
            if (!isAdded || _binding == null) return
            
            val allDevices = (bluetoothManager.getPairedDevices() ?: emptySet()).union(discoveredDevices)
            
            if (allDevices.isEmpty()) {
                binding.deviceListTitle.text = "📱 No devices found"
                binding.emptyDeviceMessage.visibility = View.VISIBLE
                // Note: emptyDeviceMessage is a LinearLayout, text is set in XML
            } else {
                binding.deviceListTitle.text = "📱 Available Devices (${allDevices.size})"
                binding.emptyDeviceMessage.visibility = View.GONE
                deviceAdapter.updateDevices(allDevices.toList(), bluetoothManager.getPairedDevices() ?: emptySet())
            }
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(requireContext(), "Error updating device list: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    


    // BluetoothDeviceAdapter.OnDeviceClickListener implementation
    override fun onDeviceClick(device: BluetoothDevice, isPaired: Boolean) {
        // Cancel any ongoing discovery
        if (bluetoothAdapter.isDiscovering) {
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_SCAN)
                == PackageManager.PERMISSION_GRANTED) {
                bluetoothAdapter.cancelDiscovery()
            }
        }

        // Show connecting status
        binding.connectionStatus.text = "⏳ Connecting to ${device.name ?: "Unknown"}..."
        binding.connectionStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_orange_dark))

        // Connect to device
        bluetoothManager.connectToDevice(device)

        // Disable scan button temporarily
        binding.btnScanDevices.isEnabled = false
        binding.btnScanDevices.postDelayed({
            binding.btnScanDevices.isEnabled = true
        }, 3000)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            1001 -> { // Bluetooth enable request
                updateBluetoothStatus()
                if (bluetoothAdapter.isEnabled) {
                    loadPairedDevices()
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            1003 -> { // Bluetooth scan permission
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    startDeviceDiscovery()
                } else {
                    binding.scanningIndicator.text = "❌ Scan permission denied"
                    binding.scanningIndicator.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateBluetoothStatus()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        try {
            if (bluetoothAdapter.isDiscovering) {
                if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_SCAN)
                    == PackageManager.PERMISSION_GRANTED) {
                    bluetoothAdapter.cancelDiscovery()
                }
            }
            requireContext().unregisterReceiver(bluetoothReceiver)
        } catch (e: Exception) {
            // Receiver might not be registered
        }
        _binding = null
    }
}