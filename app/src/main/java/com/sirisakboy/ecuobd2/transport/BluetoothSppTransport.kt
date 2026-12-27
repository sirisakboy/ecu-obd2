package com.sirisakboy.ecuobd2.transport

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

data class PairedBtDevice(
    val name: String,
    val address: String,
    val badge: String
)

object BluetoothSppHelper {
    val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    fun hasConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    fun listPairedDevices(context: Context): List<PairedBtDevice> {
        if (!hasConnectPermission(context)) return emptyList()
        val adapter = getAdapter(context) ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()
        return runCatching {
            adapter.bondedDevices.orEmpty()
                .map { device ->
                    val safeName = device.name?.takeIf { it.isNotBlank() } ?: "BT Device"
                    PairedBtDevice(
                        name = safeName,
                        address = device.address,
                        badge = classifyAdapter(safeName)
                    )
                }
                .sortedWith(
                    compareByDescending<PairedBtDevice> { it.badge != "SPP" }
                        .thenBy { it.name.lowercase() }
                )
        }.getOrDefault(emptyList())
    }

    private fun classifyAdapter(name: String): String {
        val upper = name.uppercase()
        return when {
            upper.contains("OBD") || upper.contains("ELM") || upper.contains("VLINK") || upper.contains("VGATE") -> "OBD / ELM327"
            upper.contains("VOTOL") || upper.contains("KELLY") || upper.contains("EBIKE") || upper.contains("BMS") || upper.contains("JBD") -> "E-Bike SPP"
            upper.contains("HC-05") || upper.contains("HC-06") || upper.contains("JDY") || upper.contains("ESP32") -> "Serial SPP"
            else -> "SPP"
        }
    }
}

class BluetoothSppTransport(
    private val context: Context,
    private val deviceAddress: String,
    private val scope: CoroutineScope,
    private val translateElmPrompt: Boolean = true
) : Transport {

    override val name: String = "BT-SPP ($deviceAddress)"

    private var socket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null
    private var readJob: Job? = null

    @Volatile
    private var onDataListener: ((String) -> Unit)? = null
    @Volatile
    private var onCloseListener: (() -> Unit)? = null
    @Volatile
    private var isClosed = false
    private val writeMutex = Mutex()

    @SuppressLint("MissingPermission")
    override suspend fun init() = withContext(Dispatchers.IO) {
        if (!BluetoothSppHelper.hasConnectPermission(context)) {
            throw SecurityException("ยังไม่ได้รับอนุญาตสิทธิ์ Bluetooth Connect")
        }
        val adapter = BluetoothSppHelper.getAdapter(context)
            ?: throw IOException("เครื่องนี้ไม่รองรับ Bluetooth")
        if (!adapter.isEnabled) {
            throw IOException("กรุณาเปิด Bluetooth ในเครื่องก่อนเชื่อมต่อ")
        }

        if (!BluetoothAdapter.checkBluetoothAddress(deviceAddress)) {
            throw IOException("ที่อยู่ Bluetooth ไม่ถูกต้อง: $deviceAddress")
        }
        val device: BluetoothDevice = adapter.getRemoteDevice(deviceAddress)
        runCatching { adapter.cancelDiscovery() }

        val sock = connectWithFallback(device)
        socket = sock
        inputStream = sock.inputStream
        outputStream = sock.outputStream
        isClosed = false

        readJob = scope.launch(Dispatchers.IO) {
            readLoop()
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectWithFallback(device: BluetoothDevice): BluetoothSocket {
        val primary = device.createRfcommSocketToServiceRecord(BluetoothSppHelper.SPP_UUID)
        return try {
            primary.connect()
            primary
        } catch (firstError: IOException) {
            runCatching { primary.close() }
            // Fallback for HC-05 / clone ELM327 SPP adapters using RFCOMM channel 1
            try {
                val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                val fallback = method.invoke(device, 1) as BluetoothSocket
                fallback.connect()
                fallback
            } catch (_: Exception) {
                throw IOException("เชื่อมต่อ Bluetooth SPP ไม่สำเร็จ: ${firstError.message ?: "ตรวจสอบว่าอุปกรณ์เปิดอยู่"}")
            }
        }
    }

    private suspend fun readLoop() {
        val stream = inputStream ?: return
        val buffer = ByteArray(512)
        val lineBuf = StringBuilder()
        try {
            while (scope.isActive && !isClosed) {
                val bytesRead = stream.read(buffer)
                if (bytesRead < 0) break
                for (i in 0 until bytesRead) {
                    val ch = (buffer[i].toInt() and 0xFF).toChar()
                    when (ch) {
                        '\r', '\n' -> {
                            if (lineBuf.isNotEmpty()) {
                                val line = lineBuf.toString().trim()
                                lineBuf.setLength(0)
                                if (line.isNotEmpty()) {
                                    onDataListener?.invoke(line)
                                }
                            }
                        }
                        '>' -> {
                            if (lineBuf.isNotEmpty()) {
                                val line = lineBuf.toString().trim()
                                lineBuf.setLength(0)
                                if (line.isNotEmpty()) {
                                    onDataListener?.invoke(line)
                                }
                            }
                            if (translateElmPrompt) {
                                // Elm327Engine completes pending commands on READY
                                onDataListener?.invoke("READY")
                            }
                        }
                        else -> {
                            if (lineBuf.length < 1024) {
                                lineBuf.append(ch)
                            }
                        }
                    }
                }
            }
        } catch (_: IOException) {
            // Expected when closing socket
        } finally {
            if (!isClosed) {
                isClosed = true
                runCatching { socket?.close() }
                socket = null
                onCloseListener?.invoke()
            }
        }
    }

    override fun setOnDataListener(listener: (String) -> Unit) {
        onDataListener = listener
    }

    override fun setOnCloseListener(listener: () -> Unit) {
        onCloseListener = listener
    }

    override suspend fun sendLine(line: String) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            if (isClosed) throw IOException("Bluetooth SPP ถูกตัดการเชื่อมต่อแล้ว")
            val out = outputStream ?: throw IOException("Bluetooth SPP ยังไม่ได้เชื่อมต่อ")
            val payload = if (line.endsWith("\r") || line.endsWith("\n")) line else "$line\r"
            out.write(payload.toByteArray(Charsets.US_ASCII))
            out.flush()
        }
    }

    override suspend fun close() = withContext(Dispatchers.IO) {
        isClosed = true
        readJob?.cancel()
        readJob = null
        runCatching { inputStream?.close() }
        runCatching { outputStream?.close() }
        runCatching { socket?.close() }
        inputStream = null
        outputStream = null
        socket = null
    }
}
