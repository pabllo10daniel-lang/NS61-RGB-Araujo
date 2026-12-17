package br.com.araujo.ns61rgb

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Typeface
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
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
                "Permissão USB concedida. Leia os descritores para avançar."
            } else {
                "Permissão USB não concedida."
            }
            refreshDevices()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager
        val filter = IntentFilter(permissionAction)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(permissionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(permissionReceiver, filter)
        }
        buildScreen()
        refreshDevices()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFF10131B.toInt())
        }
        root.addView(TextView(this).apply {
            text = "NS61 RGB ARAUJO"
            textSize = 25f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Central USB • Diagnóstico avançado"
            textSize = 14f
            setTextColor(0xFFADB7CC.toInt())
            setPadding(0, 6, 0, 18)
        })
        status = TextView(this).apply {
            text = "Procurando dispositivos USB..."
            textSize = 14f
            setTextColor(0xFF72E6C1.toInt())
            setPadding(0, 12, 0, 12)
        }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "ATUALIZAR DISPOSITIVOS"
            setOnClickListener { refreshDevices() }
        })
        root.addView(TextView(this).apply {
            text = "Nesta etapa, o aplicativo apenas lê informações e descritores USB. Nenhum comando RGB é enviado e nenhum firmware é alterado."
            textSize = 13f
            setTextColor(0xFFFFD58A.toInt())
            setPadding(0, 12, 0, 18)
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(list) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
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
        devices.forEach { addDeviceCard(it) }
    }

    private fun addDeviceCard(device: UsbDevice) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            setBackgroundColor(0xFF202635.toInt())
        }
        card.addView(TextView(this).apply {
            text = device.productName ?: "Produto não identificado"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
        })
        val details = TextView(this).apply {
            text = buildString {
                appendLine(device.manufacturerName ?: "Fabricante não informado")
                appendLine("VID: 0x${device.vendorId.hex4()}   PID: 0x${device.productId.hex4()}")
                appendLine("ID Android: ${device.deviceId}   Caminho: ${device.deviceName}")
                appendLine("Versão USB: ${device.version}")
                appendLine("Classe: ${device.deviceClass}   Subclasse: ${device.deviceSubclass}   Protocolo: ${device.deviceProtocol}")
                appendLine("Configurações: ${device.configurationCount}   Interfaces: ${device.interfaceCount}")
                for (i in 0 until device.interfaceCount) {
                    val intf = device.getInterface(i)
                    appendLine("Interface $i: classe ${intf.interfaceClass}, subclasse ${intf.interfaceSubclass}, protocolo ${intf.interfaceProtocol}")
                    for (e in 0 until intf.endpointCount) {
                        val ep = intf.getEndpoint(e)
                        val direction = if (ep.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"
                        val type = when (ep.type) {
                            UsbConstants.USB_ENDPOINT_XFER_CONTROL -> "CONTROLE"
                            UsbConstants.USB_ENDPOINT_XFER_ISOC -> "ISÓCRONO"
                            UsbConstants.USB_ENDPOINT_XFER_BULK -> "BULK"
                            UsbConstants.USB_ENDPOINT_XFER_INT -> "INTERRUPÇÃO"
                            else -> "?"
                        }
                        appendLine("  Endpoint $e: $direction / $type / endereço 0x${ep.address.hex2()} / pacote máx. ${ep.maxPacketSize}")
                    }
                }
                appendLine("Permissão: ${if (usbManager.hasPermission(device)) "concedida" else "necessária"}")
            }
            textSize = 13f
            setTextColor(0xFFD7DEEA.toInt())
            setPadding(0, 8, 0, 10)
        }
        card.addView(details)

        val permissionGranted = usbManager.hasPermission(device)
        card.addView(Button(this).apply {
            text = if (permissionGranted) "PERMISSÃO USB CONCEDIDA" else "SOLICITAR PERMISSÃO USB"
            isEnabled = !permissionGranted
            setOnClickListener { requestUsbPermission(device) }
        })
        card.addView(Button(this).apply {
            text = "LER DESCRITORES USB"
            isEnabled = permissionGranted
            setOnClickListener { readRawDescriptors(device, card) }
        })
        val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 14 }
        list.addView(card, params)
    }

    private fun readRawDescriptors(device: UsbDevice, card: LinearLayout) {
        val connection: UsbDeviceConnection? = usbManager.openDevice(device)
        if (connection == null) {
            status.text = "Não foi possível abrir o dispositivo. Confira a conexão e a permissão."
            return
        }
        try {
            val bytes = connection.rawDescriptors
            val hex = bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
            val descriptorText = TextView(this).apply {
                text = if (hex.isBlank()) "O Android não retornou descritores brutos para este dispositivo."
                else "DESCRITORES BRUTOS (somente leitura)\n$hex"
                textSize = 12f
                setTextColor(0xFF72E6C1.toInt())
                setPadding(0, 12, 0, 8)
                setTextIsSelectable(true)
            }
            card.addView(descriptorText)
            card.addView(Button(this).apply {
                text = "COMPARTILHAR DADOS USB"
                isEnabled = hex.isNotBlank()
                setOnClickListener {
                    val report = buildString {
                        appendLine("NS61 RGB ARAUJO — RELATÓRIO USB")
                        appendLine("Produto: ${device.productName ?: "não identificado"}")
                        appendLine("Fabricante: ${device.manufacturerName ?: "não informado"}")
                        appendLine("VID: 0x${device.vendorId.hex4()}  PID: 0x${device.productId.hex4()}")
                        appendLine("Caminho: ${device.deviceName}")
                        appendLine("Interfaces: ${device.interfaceCount}")
                        appendLine("Descritores brutos:")
                        appendLine(hex)
                    }
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Relatório USB do NS61")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    startActivity(Intent.createChooser(send, "Enviar diagnóstico USB"))
                }
            })

            card.addView(Button(this).apply {
                text = "LER HID REPORT DESCRIPTORS"
                setOnClickListener { readHidReportDescriptors(device, card) }
            })

            status.text = "Descritores lidos. Use COMPARTILHAR DADOS USB para enviar o relatório."
        } catch (e: Exception) {
            status.text = "Falha ao ler descritores: ${e.message ?: "erro desconhecido"}"
        } finally {
            connection.close()
        }
    }


    private fun readHidReportDescriptors(device: UsbDevice, card: LinearLayout) {
        val connection = usbManager.openDevice(device)
        if (connection == null) {
            status.text = "Não foi possível abrir o dispositivo para ler os descritores HID."
            return
        }
        try {
            val raw = connection.rawDescriptors
            val lengths = parseHidReportDescriptorLengths(raw)
            if (lengths.isEmpty()) {
                status.text = "Nenhum HID Report Descriptor foi localizado nos descritores USB."
                return
            }
            val reports = mutableListOf<Pair<Int, String>>()
            val failures = mutableListOf<String>()
            for ((interfaceNumber, length) in lengths) {
                val usbInterface = (0 until device.interfaceCount)
                    .map { device.getInterface(it) }
                    .firstOrNull { it.id == interfaceNumber }
                if (usbInterface == null) {
                    failures.add("Interface $interfaceNumber: interface não encontrada na API USB do Android.")
                    continue
                }

                // Alguns controladores HID só respondem ao GET_DESCRIPTOR depois
                // que a interface correspondente foi reivindicada pelo app.
                val claimed = connection.claimInterface(usbInterface, true)
                if (!claimed) {
                    failures.add("Interface $interfaceNumber: Android não conseguiu reivindicar a interface.")
                    continue
                }

                try {
                    val buffer = ByteArray(length)
                    val received = connection.controlTransfer(
                        UsbConstants.USB_DIR_IN or UsbConstants.USB_TYPE_STANDARD or 0x01,
                        0x06,       // GET_DESCRIPTOR
                        0x2200,     // HID Report Descriptor (0x22), índice 0
                        interfaceNumber,
                        buffer,
                        length,
                        5000
                    )
                    if (received > 0) {
                        val hex = buffer.take(received).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
                        reports.add(interfaceNumber to hex)
                    } else {
                        failures.add("Interface $interfaceNumber: GET_DESCRIPTOR retornou $received após claimInterface (comprimento solicitado: $length).")
                    }
                } finally {
                    connection.releaseInterface(usbInterface)
                }
            }
            val reportText = buildString {
                appendLine("NS61 RGB ARAUJO — HID REPORT DESCRIPTORS")
                appendLine("Produto: ${device.productName ?: "não identificado"}")
                appendLine("Fabricante: ${device.manufacturerName ?: "não informado"}")
                appendLine("VID: 0x${device.vendorId.hex4()}  PID: 0x${device.productId.hex4()}")
                appendLine("Método: GET_DESCRIPTOR HID com claimInterface")
                for ((interfaceNumber, hex) in reports) {
                    appendLine()
                    appendLine("INTERFACE $interfaceNumber")
                    appendLine(hex)
                }
                if (failures.isNotEmpty()) {
                    appendLine()
                    appendLine("FALHAS")
                    failures.forEach { appendLine(it) }
                }
            }
            val output = TextView(this).apply {
                text = reportText
                textSize = 12f
                setTextColor(0xFF9EDCFF.toInt())
                setPadding(0, 12, 0, 8)
                setTextIsSelectable(true)
            }
            card.addView(output)
            card.addView(Button(this).apply {
                text = "COMPARTILHAR DESCRITORES HID"
                setOnClickListener {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "HID Report Descriptors — NS61")
                        putExtra(Intent.EXTRA_TEXT, reportText)
                    }
                    startActivity(Intent.createChooser(send, "Enviar descritores HID"))
                }
            })
            status.text = "Leitura HID concluída: ${reports.size} interface(s) lida(s), ${failures.size} falha(s)."
        } catch (e: Exception) {
            status.text = "Falha na leitura HID: ${e.message ?: "erro desconhecido"}"
        } finally {
            connection.close()
        }
    }

    private fun parseHidReportDescriptorLengths(bytes: ByteArray): List<Pair<Int, Int>> {
        fun u8(index: Int) = bytes[index].toInt() and 0xFF
        fun u16(index: Int) = u8(index) or (u8(index + 1) shl 8)
        val result = mutableListOf<Pair<Int, Int>>()
        var currentInterface = -1
        var offset = 0
        while (offset + 2 <= bytes.size) {
            val length = u8(offset)
            if (length < 2 || offset + length > bytes.size) break
            val type = u8(offset + 1)
            if (type == 0x04 && length >= 9) {
                currentInterface = u8(offset + 2)
            } else if (type == 0x21 && length >= 9 && currentInterface >= 0) {
                val subordinateCount = u8(offset + 5)
                var subordinateOffset = offset + 6
                repeat(subordinateCount) {
                    if (subordinateOffset + 3 <= offset + length) {
                        val subordinateType = u8(subordinateOffset)
                        val subordinateLength = u16(subordinateOffset + 1)
                        if (subordinateType == 0x22 && subordinateLength > 0) {
                            result.add(currentInterface to subordinateLength)
                        }
                        subordinateOffset += 3
                    }
                }
            }
            offset += length
        }
        return result.distinct()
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

    private fun Int.hex4() = toString(16).uppercase().padStart(4, '0')
    private fun Int.hex2() = toString(16).uppercase().padStart(2, '0')
}
