package com.hayalos.launcher

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import java.util.UUID

/**
 * Optional BLE discovery for HayCast. The URL/token characteristic is readable only
 * over an encrypted, bonded BLE connection; BLE never grants remote-control scopes.
 */
internal object HayCastBleBridge {
    private val serviceUuid = UUID.fromString("b1c0a501-6f8d-4d35-9a3c-484159414c4f")
    private val connectionUuid = UUID.fromString("b1c0a502-6f8d-4d35-9a3c-484159414c4f")

    @Volatile private var gattServer: BluetoothGattServer? = null
    @Volatile private var advertiser: android.bluetooth.le.BluetoothLeAdvertiser? = null
    @Volatile private var advertising = false
    @Volatile private var lastStatus = "BLE kapalı"

    fun isRunning(): Boolean = advertising

    fun requiredRuntimePermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                android.Manifest.permission.BLUETOOTH_ADVERTISE,
                android.Manifest.permission.BLUETOOTH_CONNECT
            )
        } else emptyArray()

    fun hasPermissions(context: Context): Boolean =
        requiredRuntimePermissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    fun status(): String = lastStatus

    @SuppressLint("MissingPermission")
    @Synchronized
    fun start(context: Context): String {
        if (!hasPermissions(context)) {
            lastStatus = "Bluetooth yayın ve bağlantı izinleri gerekli."
            return lastStatus
        }
        if (HayCastRelayClient.currentPairingUrl().isBlank()) {
            lastStatus = "BLE ile telefon eşleştirmek için önce HTTPS rölesini başlat."
            return lastStatus
        }
        stop()
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: return "Bluetooth yöneticisi bulunamadı."
        val adapter = manager.adapter ?: return "Bu cihazda Bluetooth donanımı yok."
        if (!adapter.isEnabled) return "Önce TV'nin Bluetooth özelliğini aç."
        val bleAdvertiser = adapter.bluetoothLeAdvertiser
            ?: return "Bu TV BLE yayıncısı (peripheral) olarak çalışmayı desteklemiyor."
        val server = manager.openGattServer(context.applicationContext, callback)
            ?: return "BLE GATT sunucusu başlatılamadı."
        val service = BluetoothGattService(serviceUuid, BluetoothGattService.SERVICE_TYPE_PRIMARY)
        val characteristic = BluetoothGattCharacteristic(
            connectionUuid,
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED_MITM
        )
        service.addCharacteristic(characteristic)
        if (!server.addService(service)) {
            server.close()
            return "HayCast BLE servisi kaydedilemedi."
        }
        gattServer = server
        advertiser = bleAdvertiser
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .setConnectable(true)
            .setTimeout(0)
            .build()
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(serviceUuid))
            .build()
        return try {
            bleAdvertiser.startAdvertising(settings, data, advertiseCallback)
            lastStatus = "HayCast BLE keşfi başlatıldı. Telefon Bluetooth ayarlarından HayCast cihazını bulup eşleştirebilir."
            lastStatus
        } catch (error: SecurityException) {
            stop()
            lastStatus = "Bluetooth izni verilmedi: ${error.message.orEmpty()}"
            lastStatus
        } catch (error: Exception) {
            stop()
            lastStatus = "BLE başlatılamadı: ${error.message.orEmpty()}"
            lastStatus
        }
    }

    @SuppressLint("MissingPermission")
    @Synchronized
    fun stop() {
        runCatching { advertiser?.stopAdvertising(advertiseCallback) }
        runCatching { gattServer?.clearServices() }
        runCatching { gattServer?.close() }
        advertiser = null
        gattServer = null
        advertising = false
        lastStatus = "BLE kapalı"
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            advertising = true
            lastStatus = "HayCast BLE yayında; güvenli eşleştirme bekleniyor."
        }

        override fun onStartFailure(errorCode: Int) {
            advertising = false
            lastStatus = when (errorCode) {
                ADVERTISE_FAILED_DATA_TOO_LARGE -> "BLE yayını verisi çok büyük."
                ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "TV başka BLE yayınları nedeniyle yeni yayın açamıyor."
                ADVERTISE_FAILED_ALREADY_STARTED -> "HayCast BLE zaten yayında."
                ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "TV BLE peripheral reklamını desteklemiyor."
                else -> "BLE yayın hatası: $errorCode"
            }
        }
    }

    private val callback = object : BluetoothGattServerCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothGatt.STATE_CONNECTED) {
                lastStatus = "BLE cihazı bağlandı; güvenli eşleştirme doğrulanıyor."
            } else if (newState == BluetoothGatt.STATE_DISCONNECTED) {
                lastStatus = if (advertising) "HayCast BLE yayında; bağlantı bekleniyor." else "BLE bağlantısı kapandı."
            }
        }

        @SuppressLint("MissingPermission")
        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            val server = gattServer ?: return
            if (characteristic.uuid != connectionUuid) {
                server.sendResponse(device, requestId, BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED, offset, null)
                return
            }
            if (device.bondState != BluetoothDevice.BOND_BONDED) {
                server.sendResponse(device, requestId, BluetoothGatt.GATT_INSUFFICIENT_AUTHENTICATION, offset, null)
                lastStatus = "Telefonun Bluetooth eşleştirmesini tamamlaması bekleniyor."
                return
            }
            val payload = HayTvPhoneRemote.currentBleConnectionUrl().toByteArray(Charsets.UTF_8)
            if (payload.isEmpty() || offset > payload.size) {
                server.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
                lastStatus = "Önce HayCast QR bağlantısını başlat."
                return
            }
            server.sendResponse(
                device,
                requestId,
                BluetoothGatt.GATT_SUCCESS,
                offset,
                payload.copyOfRange(offset, payload.size)
            )
            lastStatus = "Eşleştirilmiş telefona HayCast bağlantı adresi verildi."
        }
    }
}
