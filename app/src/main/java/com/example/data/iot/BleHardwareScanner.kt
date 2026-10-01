package com.example.data.iot

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DiscoveredBleDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    val isMediBox: Boolean
)

class BleHardwareScanner(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredBleDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredBleDevice>> = _discoveredDevices.asStateFlow()

    private val _scannerStatus = MutableStateFlow("Ready to scan")
    val scannerStatus: StateFlow<String> = _scannerStatus.asStateFlow()

    private var scanCallback: ScanCallback? = null

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    fun hasPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val scanGranted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
            val connectGranted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            scanGranted && connectGranted
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun startBleScan(onComplete: (() -> Unit)? = null) {
        if (!isBluetoothSupported()) {
            _scannerStatus.value = "Bluetooth is not supported on this device"
            return
        }

        if (!isBluetoothEnabled()) {
            _scannerStatus.value = "Bluetooth is disabled. Please turn on Bluetooth."
            return
        }

        if (!hasPermissions()) {
            _scannerStatus.value = "Bluetooth scan permissions required"
            return
        }

        val leScanner = bluetoothAdapter?.bluetoothLeScanner
        if (leScanner == null) {
            _scannerStatus.value = "BLE Scanner unavailable"
            return
        }

        stopBleScan()
        _discoveredDevices.value = emptyList()
        _isScanning.value = true
        _scannerStatus.value = "Scanning for MediBox BLE peripherals..."

        scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                result?.let { res ->
                    val device = res.device
                    val name = try {
                        device.name ?: "Unknown BLE Device"
                    } catch (e: Exception) {
                        "Unknown BLE Device"
                    }
                    val address = device.address ?: "00:00:00:00:00:00"
                    val isMediBox = name.contains("MediBox", ignoreCase = true) ||
                            name.contains("ESP32", ignoreCase = true) ||
                            name.contains("SmartPill", ignoreCase = true)

                    val discovered = DiscoveredBleDevice(
                        name = name,
                        address = address,
                        rssi = res.rssi,
                        isMediBox = isMediBox
                    )

                    val currentList = _discoveredDevices.value.toMutableList()
                    val existingIndex = currentList.indexOfFirst { it.address == address }
                    if (existingIndex >= 0) {
                        currentList[existingIndex] = discovered
                    } else {
                        currentList.add(discovered)
                    }
                    // Sort MediBox devices to the top
                    currentList.sortByDescending { (if (it.isMediBox) 1000 else 0) + it.rssi }
                    _discoveredDevices.value = currentList
                }
            }

            override fun onScanFailed(errorCode: Int) {
                _isScanning.value = false
                _scannerStatus.value = "BLE Scan failed with code $errorCode"
                Log.w("BleHardwareScanner", "Scan failed: $errorCode")
            }
        }

        try {
            leScanner.startScan(scanCallback)
        } catch (e: SecurityException) {
            _isScanning.value = false
            _scannerStatus.value = "Missing Bluetooth permissions: ${e.message}"
        }
    }

    @SuppressLint("MissingPermission")
    fun stopBleScan() {
        if (_isScanning.value && scanCallback != null) {
            try {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
            } catch (e: Exception) {
                Log.w("BleHardwareScanner", "Stop scan exception: ${e.message}")
            }
        }
        _isScanning.value = false
        if (_scannerStatus.value.startsWith("Scanning")) {
            _scannerStatus.value = "Scan complete (${_discoveredDevices.value.size} devices found)"
        }
    }
}
