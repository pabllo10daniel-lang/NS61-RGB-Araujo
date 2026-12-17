package br.com.araujo.ns61rgb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Typeface
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var usbManager: UsbManager
    private lateinit var status: TextView
    private lateinit var list: LinearLayout

    private val permissionAction = "br.com.araujo.ns61rgb.USB_PERMISSION"

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != permissionAction) return
            val device = if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
            }
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            status.text = if (granted && device != null) {
                "Permissão USB concedida para ${device.deviceName}."
            } else {
                "Permissão USB não concedida."
            }
            refreshDevices()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager
        registerPermissionReceiver()
        buildScreen()
        refreshDevices()
    }

    private fun registerPermissionReceiver() {
        val filter = IntentFilter(permissionAction)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(permissionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(permissionReceiver, filter)
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF10131B.toInt())
        }

        val title = TextView(this).apply {
            text = "NS61 RGB ARAUJO"
            textSize = 25f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "Central USB • Diagnóstico do teclado"
            textSize = 14f
            setTextColor(0xFFADB7CC.toInt())
            setPadding(0, 6, 0, 18)
        }
        root.addView(subtitle)

        status = TextView(this).apply {
            text = "Procurando dispositivos USB..."
            textSize = 14f
            setTextColor(0xFF72E6C1.toInt())
            setPadding(0, 12, 0, 12)
        }
        root.addView(status)

        val refresh = Button(this).apply {
            text = "ATUALIZAR DISPOSITIVOS"
            setOnClickListener { refreshDevices() }
        }
        root.addView(refresh)

        val warning = TextView(this).apply {
            text = "Esta versão identifica o teclado e exibe dados USB. Ainda não envia comandos RGB: primeiro precisamos confirmar o controlador e o protocolo do NS61."
            textSize = 13f
            setTextColor(0xFFFFD58A.toInt())
            setPadding(0, 12, 0, 18)
        }
        root.addView(warning)

        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        setContentView(root)
    }

    private fun refreshDevices() {
        list.removeAllViews()
        val devices = usbManager.deviceList.values.toList()
        if (devices.isEmpty()) {
            status.text = "Nenhum dispositivo USB encontrado. Confira o hub e reconecte o teclado."
            return
        }
        status.text = "${devices.size} dispositivo(s) USB encontrado(s)."
        devices.forEach { device -> addDeviceCard(device) }
    }

    private fun addDeviceCard(device: UsbDevice) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            setBackgroundColor(0xFF202635.toInt())
        }
        val product = device.productName ?: "Produto não identificado"
        val manufacturer = device.manufacturerName ?: "Fabricante não informado"
        val heading = TextView(this).apply {
            text = "$product"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
        }
        card.addView(heading)
        val details = TextView(this).apply {
            text = buildString {
                appendLine(manufacturer)
                appendLine("Fabricante ID: 0x${device.vendorId.toString(16).uppercase().padStart(4, '0')}")
                appendLine("Produto ID: 0x${device.productId.toString(16).uppercase().padStart(4, '0')}")
                appendLine("USB: classe ${device.deviceClass}, subclasse ${device.deviceSubclass}, protocolo ${device.deviceProtocol}")
                appendLine("Interfaces: ${device.interfaceCount}")
                for (i in 0 until device.interfaceCount) {
                    val intf = device.getInterface(i)
                    appendLine("  Interface $i — classe ${intf.interfaceClass}, subclasse ${intf.interfaceSubclass}, protocolo ${intf.interfaceProtocol}, endpoints ${intf.endpointCount}")
                    for (e in 0 until intf.endpointCount) {
                        val ep = intf.getEndpoint(e)
                        val direction = if (ep.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"
                        appendLine("    Endpoint $e: $direction, tipo ${ep.type}, endereço 0x${ep.address.toString(16)}")
                    }
                }
            }
            textSize = 13f
            setTextColor(0xFFD7DEEA.toInt())
            setPadding(0, 8, 0, 10)
        }
        card.addView(details)
        val permissionButton = Button(this).apply {
            text = if (usbManager.hasPermission(device)) "PERMISSÃO JÁ CONCEDIDA" else "SOLICITAR PERMISSÃO USB"
            isEnabled = !usbManager.hasPermission(device)
            setOnClickListener { requestUsbPermission(device) }
        }
        card.addView(permissionButton)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 14 }
        list.addView(card, params)
    }

    private fun requestUsbPermission(device: UsbDevice) {
        val intent = Intent(permissionAction).setPackage(packageName)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val pendingIntent = PendingIntent.getBroadcast(this, device.deviceId, intent, flags)
        usbManager.requestPermission(device, pendingIntent)
        status.text = "Aguardando autorização USB..."
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(permissionReceiver)
    }
}
