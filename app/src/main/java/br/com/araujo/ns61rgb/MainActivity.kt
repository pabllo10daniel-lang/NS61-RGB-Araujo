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
import android.widget.SeekBar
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
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(0xFF090D16.toInt())
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 28)
            setBackgroundColor(0xFF090D16.toInt())
        }
        root.addView(TextView(this).apply {
            text = "NS61"
            textSize = 13f
            letterSpacing = 0.22f
            setTextColor(0xFF72E6C1.toInt())
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "RGB CONTROL"
            textSize = 30f
            letterSpacing = 0.04f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 2, 0, 0)
        })
        root.addView(TextView(this).apply {
            text = "Seu teclado. Sua iluminação. Seu estilo."
            textSize = 14f
            setTextColor(0xFF9AA8BD.toInt())
            setPadding(0, 4, 0, 18)
        })
        val statusPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            setBackgroundColor(0xFF151E2D.toInt())
        }
        statusPanel.addView(TextView(this).apply {
            text = "DISPOSITIVO"
            textSize = 11f
            letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF8292AA.toInt())
        })
        status = TextView(this).apply {
            text = "Procurando o New Sunny NS61..."
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF72E6C1.toInt())
            setPadding(0, 7, 0, 0)
        }
        statusPanel.addView(status)
        root.addView(statusPanel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 12 })
        root.addView(Button(this).apply {
            text = "CONECTAR / ATUALIZAR TECLADO"
            setOnClickListener { refreshDevices() }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 18 })
        root.addView(TextView(this).apply {
            text = "PAINEL EXCLUSIVO • USB 36AE:FE61"
            textSize = 11f
            letterSpacing = 0.10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF72E6C1.toInt())
            setPadding(0, 0, 0, 8)
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun refreshDevices() {
        list.removeAllViews()
        val devices = usbManager.deviceList.values.filter { it.vendorId == 0x36AE && it.productId == 0xFE61 }
        if (devices.isEmpty()) {
            status.text = "NS61 não encontrado. Confira o cabo, o hub USB e a conexão com o Samsung."
            return
        }
        status.text = "NS61 reconhecido • ${devices.size} unidade(s) conectada(s)."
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

        if (device.vendorId == 0x36AE && device.productId == 0xFE61) addRgbControls(device, card)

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


    private fun addRgbControls(device: UsbDevice, card: LinearLayout) {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 14, 14, 14)
            setBackgroundColor(0xFF172B35.toInt())
        }
        panel.addView(TextView(this).apply {
            text = "CONTROLE RGB • INTERFACE 2"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF72E6C1.toInt())
        })
        panel.addView(TextView(this).apply {
            text = "Protocolo SDCX / SDINNOVATION • relatórios HID de 64 bytes"
            textSize = 12f
            setTextColor(0xFFD7DEEA.toInt())
            setPadding(0, 4, 0, 10)
        })
        val feedback = TextView(this).apply {
            text = "Consulte a configuração antes de aplicar alterações."
            textSize = 13f
            setTextColor(0xFFFFD58A.toInt())
            setPadding(0, 4, 0, 8)
        }
        panel.addView(feedback)
        var mode = 1
        var brightness = 4
        var speed = 2
        var hue = 190
        var saturation = 220
        var value = 255
        fun applyConfig() {
            feedback.text = writeLightConfig(device, mode, brightness, speed, hue, saturation, value)
        }
        fun applyModeDefaults(modeValue: Int) {
            val result = this@MainActivity.applyModeDefaults(device, modeValue)
            val cfg = result.first
            if (cfg == null) feedback.text = result.second
            else {
                mode = modeValue
                brightness = cfg[3].coerceIn(0, 4)
                speed = cfg[4].coerceIn(0, 4)
                hue = cfg[8]
                saturation = cfg[9]
                value = cfg[10]
                feedback.text = writeLightConfig(device, mode, brightness, speed, hue, saturation, value)
            }
        }
        panel.addView(Button(this).apply {
            text = "LER CONFIGURAÇÃO RGB ATUAL"
            setOnClickListener {
                val result = readLightConfig(device)
                val cfg = result.first
                if (cfg == null) feedback.text = result.second
                else {
                    mode = cfg[2]
                    brightness = cfg[3].coerceIn(0, 4)
                    speed = cfg[4].coerceIn(0, 4)
                    hue = cfg[8]
                    saturation = cfg[9]
                    value = cfg[10]
                    feedback.text = "Leitura concluída • modo $mode • brilho $brightness/4 • velocidade $speed/4 • HSV($hue,$saturation,$value)"
                }
            }
        })
        panel.addView(Button(this).apply {
            text = "MAPEAR EFEITOS DISPONÍVEIS NO FIRMWARE"
            setOnClickListener {
                feedback.text = "Consultando modos suportados pelo NS61 (somente leitura)..."
                Thread {
                    val result = probeModeDefaults(device)
                    runOnUiThread { feedback.text = result }
                }.start()
            }
        })
        panel.addView(TextView(this).apply {
            text = "EFEITO DE ILUMINAÇÃO"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 12, 0, 4)
        })
        val modes = listOf("Desligado" to 0, "Fixo" to 1, "Respiração" to 2, "Ao pressionar" to 3, "Maré" to 4, "Personalizado" to 5)
        modes.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { (label, modeValue) ->
                row.addView(Button(this).apply {
                    text = label
                    setOnClickListener { applyModeDefaults(modeValue) }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            panel.addView(row)
        }
        fun addSlider(label: String, initial: Int, onValue: (Int) -> Unit) {
            panel.addView(TextView(this).apply {
                text = label
                textSize = 13f
                setTextColor(0xFFD7DEEA.toInt())
                setPadding(0, 8, 0, 0)
            })
            panel.addView(SeekBar(this).apply {
                max = 4
                progress = initial
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {}
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) { onValue(seekBar?.progress ?: initial) }
                })
            })
        }
        addSlider("Brilho (0–4)", brightness) { brightness = it; applyConfig() }
        addSlider("Velocidade (0–4)", speed) { speed = it; applyConfig() }
        panel.addView(TextView(this).apply {
            text = "CORES"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 12, 0, 4)
        })
        val colors = listOf(
            "Vermelho" to Triple(0, 255, 255), "Laranja" to Triple(22, 255, 255),
            "Amarelo" to Triple(42, 255, 255), "Verde" to Triple(85, 255, 255),
            "Ciano" to Triple(128, 255, 255), "Azul" to Triple(160, 255, 255),
            "Roxo" to Triple(190, 255, 255), "Rosa" to Triple(225, 190, 255),
            "Branco" to Triple(0, 0, 255)
        )
        colors.chunked(3).forEach { group ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            group.forEach { (name, hsv) ->
                row.addView(Button(this).apply {
                    text = name
                    setOnClickListener {
                        hue = hsv.first; saturation = hsv.second; value = hsv.third
                        if (mode == 0) mode = 1
                        applyConfig()
                    }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            panel.addView(row)
        }
        panel.addView(Button(this).apply {
            text = "APLICAR COR / CONFIGURAÇÃO"
            setOnClickListener { applyConfig() }
        })
        card.addView(panel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 14 })
    }

    private fun findVendorEndpoints(device: UsbDevice): Triple<android.hardware.usb.UsbInterface, android.hardware.usb.UsbEndpoint, android.hardware.usb.UsbEndpoint>? {
        val intf = (0 until device.interfaceCount).map { device.getInterface(it) }
            .firstOrNull { it.id == 2 && it.interfaceClass == UsbConstants.USB_CLASS_HID } ?: return null
        val input = (0 until intf.endpointCount).map { intf.getEndpoint(it) }
            .firstOrNull { it.direction == UsbConstants.USB_DIR_IN && it.maxPacketSize >= 64 } ?: return null
        val output = (0 until intf.endpointCount).map { intf.getEndpoint(it) }
            .firstOrNull { it.direction == UsbConstants.USB_DIR_OUT && it.maxPacketSize >= 64 } ?: return null
        return Triple(intf, input, output)
    }

    private fun vendorExchange(device: UsbDevice, command: ByteArray): Pair<ByteArray?, String> {
        val endpoints = findVendorEndpoints(device) ?: return null to "Interface RGB 2 ou endpoints de 64 bytes não encontrados."
        val connection = usbManager.openDevice(device) ?: return null to "Não foi possível abrir o teclado. Verifique a permissão USB."
        try {
            if (!connection.claimInterface(endpoints.first, true)) return null to "O Android não conseguiu reservar a interface RGB."
            try {
                val packet = ByteArray(64)
                command.copyInto(packet, endIndex = minOf(command.size, packet.size))
                val sent = connection.bulkTransfer(endpoints.third, packet, packet.size, 1200)
                if (sent != 64) return null to "Falha ao enviar relatório RGB (retorno $sent)."
                for (attempt in 0 until 4) {
                    val response = ByteArray(64)
                    val count = connection.bulkTransfer(endpoints.second, response, response.size, 900)
                    if (count > 0) {
                        val data = response.copyOf(count)
                        // 0xAA 0xFA é ACK intermediário; aguarde o relatório de dados.
                        if (count >= 2 && (data[0].toInt() and 0xFF) == 0xAA && (data[1].toInt() and 0xFF) == 0xFA) continue
                        return data to "Comunicação USB concluída."
                    }
                }
                return null to "O comando foi enviado, mas o teclado não respondeu no tempo limite."
            } finally {
                connection.releaseInterface(endpoints.first)
            }
        } catch (e: Exception) {
            return null to "Erro na comunicação RGB: ${e.message ?: "desconhecido"}"
        } finally {
            connection.close()
        }
    }



    // Consulta presets do firmware sem gravar configurações nem alterar LEDs.
    // O NS61 ainda não tem uma tabela de modos validada; não inventamos nomes.
    private fun probeModeDefaults(device: UsbDevice): String {
        val found = mutableListOf<String>()
        for (modeValue in 0..20) {
            val command = ByteArray(64)
            command[0] = 0x06
            command[1] = 0x16
            command[4] = 0x01
            command[6] = modeValue.toByte()
            val (response, _) = vendorExchange(device, command)
            if (response != null && response.size >= 16 && (response[0].toInt() and 0xFF) == 0xAA) {
                val p = response.map { it.toInt() and 0xFF }
                found.add("Modo ${modeValue} • brilho ${p[8]} • velocidade ${p[9]} • direção ${p[10]}")
            }
        }
        return if (found.isEmpty()) {
            "O firmware não confirmou nenhum preset nesta varredura. Nenhuma configuração foi gravada."
        } else {
            "MODOS QUE RESPONDERAM AO FIRMWARE (nomes ainda não confirmados):\n" +
                found.joinToString("\n") +
                "\n\nConsulta somente leitura. Nenhuma configuração foi alterada."
        }
    }

    private fun applyModeDefaults(device: UsbDevice, mode: Int): Pair<IntArray?, String> {
        val command = ByteArray(64)
        command[0] = 0x06
        command[1] = 0x16
        command[4] = 0x01
        command[6] = mode.coerceIn(0, 5).toByte()
        val (response, message) = vendorExchange(device, command)
        if (response == null) return null to message
        if (response.size < 16 || (response[0].toInt() and 0xFF) != 0xAA) {
            return null to "O firmware não retornou os padrões do modo solicitado."
        }
        val cfg = IntArray(11) { response.getOrElse(5 + it) { 0 }.toInt() and 0xFF }
        cfg[2] = mode.coerceIn(0, 5)
        return cfg to "Padrões do modo consultados no firmware."
    }

    private fun readLightConfig(device: UsbDevice): Pair<IntArray?, String> {
        val command = ByteArray(64)
        command[0] = 0x06; command[1] = 0x0A
        val (response, message) = vendorExchange(device, command)
        if (response == null) return null to message
        if (response.size < 16 || (response[0].toInt() and 0xFF) != 0xAA) {
            return null to "Resposta fora do formato esperado: " + response.take(12).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
        }
        val cfg = IntArray(11) { response.getOrElse(5 + it) { 0 }.toInt() and 0xFF }
        return cfg to "Configuração RGB lida."
    }

    private fun writeLightConfig(device: UsbDevice, mode: Int, brightness: Int, speed: Int, hue: Int, saturation: Int, value: Int): String {
        val packet = ByteArray(64)
        packet[0] = 0x06; packet[1] = 0x0B; packet[2] = 0x0B
        packet[5] = 0x01; packet[6] = 0x00
        packet[7] = mode.coerceIn(0, 5).toByte()
        packet[8] = brightness.coerceIn(0, 4).toByte()
        packet[9] = speed.coerceIn(0, 4).toByte()
        packet[10] = 0x00
        packet[11] = if (mode == 0) 0x00 else 0x01
        packet[12] = 0x00
        packet[13] = hue.coerceIn(0, 255).toByte()
        packet[14] = saturation.coerceIn(0, 255).toByte()
        packet[15] = value.coerceIn(0, 255).toByte()
        val (response, message) = vendorExchange(device, packet)
        return if (response != null) "Comando RGB enviado. Resposta do teclado recebida." else message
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
