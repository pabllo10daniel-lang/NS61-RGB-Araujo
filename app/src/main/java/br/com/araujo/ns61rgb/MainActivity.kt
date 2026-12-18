package br.com.araujo.ns61rgb

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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

private const val NS61_RGB_SLOT_COUNT = 127
private const val NS61_CUSTOM_MODE = 16

// Mapa HH-61 extraído del perfil 36AE:FE61 del configurador SDCX.
private val NS61_KEYS = listOf(
    "Esc" to 0,
    "1" to 22,
    "2" to 23,
    "3" to 24,
    "4" to 25,
    "5" to 26,
    "6" to 27,
    "7" to 28,
    "8" to 29,
    "9" to 30,
    "0" to 31,
    "-" to 32,
    "+" to 33,
    "Back" to 34,
    "Tab" to 42,
    "Q" to 43,
    "W" to 44,
    "E" to 45,
    "R" to 46,
    "T" to 47,
    "Y" to 48,
    "U" to 49,
    "I" to 50,
    "O" to 51,
    "P" to 52,
    "[" to 53,
    "]" to 54,
    "\\" to 55,
    "Caps" to 63,
    "A" to 64,
    "S" to 65,
    "D" to 66,
    "F" to 67,
    "G" to 68,
    "H" to 69,
    "J" to 70,
    "K" to 71,
    "L" to 72,
    ";" to 73,
    "'" to 74,
    "Enter" to 76,
    "Shift" to 84,
    "Z" to 86,
    "X" to 87,
    "C" to 88,
    "V" to 89,
    "B" to 90,
    "N" to 91,
    "M" to 92,
    "<" to 93,
    ">" to 94,
    "?" to 95,
    "Shift" to 97,
    "Ctrl" to 105,
    "Win" to 106,
    "Alt" to 107,
    "Space" to 111,
    "Alt" to 115,
    "App" to 116,
    "Ctrl" to 117,
    "Fn" to 118
)

class MainActivity : Activity() {
    private lateinit var usbManager: UsbManager
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private val permissionAction = "br.com.araujo.ns61rgb.USB_PERMISSION"
    private var effectPreviewView: EffectPreviewView? = null
    private var effectFeedback: TextView? = null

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
        window.statusBarColor = 0xFF080B12.toInt()
        window.navigationBarColor = 0xFF080B12.toInt()
        window.decorView.systemUiVisibility = 0
        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(0xFF080B12.toInt()) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 24, 20, 30)
            setBackgroundColor(0xFF080B12.toInt())
        }
        root.addView(TextView(this).apply {
            text = "NS61  /  ARAUJO"; textSize = 12f; letterSpacing = 0.18f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(0xFF71F5D0.toInt())
        })
        root.addView(TextView(this).apply {
            text = "CONTROL CENTER"; textSize = 27f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFF5F7FC.toInt()); setPadding(0, 5, 0, 2)
        })
        root.addView(TextView(this).apply {
            text = "Iluminação • Personalização • New Sunny NS61"; textSize = 13f
            setTextColor(0xFF8D9AAF.toInt()); setPadding(0, 0, 0, 18)
        })
        val devicePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(16, 14, 16, 14)
            background = roundedBackground(0xFF151D2A.toInt())
        }
        devicePanel.addView(TextView(this).apply {
            text = "SEU DISPOSITIVO"; textSize = 10f; letterSpacing = 0.14f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(0xFF8292AA.toInt())
        })
        status = TextView(this).apply {
            text = "Procurando seu NS61..."; textSize = 15f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(0xFF71F5D0.toInt()); setPadding(0, 6, 0, 0)
        }
        devicePanel.addView(status)
        root.addView(devicePanel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 14 })
        root.addView(TextView(this).apply {
            text = "VISUALIZAÇÃO DO TECLADO"; textSize = 11f; letterSpacing = 0.12f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(0xFFA8B5C8.toInt()); setPadding(2, 4, 0, 9)
        })
        addKeyboardPreview(root)
        root.addView(Button(this).apply {
            text = "CONECTAR / ATUALIZAR NS61"; setOnClickListener { refreshDevices() }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = 14; bottomMargin = 16 })
        root.addView(TextView(this).apply {
            text = "LIGHTING STUDIO"; textSize = 11f; letterSpacing = 0.14f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(0xFF71F5D0.toInt()); setPadding(2, 4, 0, 8)
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(list)
        scroll.addView(root); setContentView(scroll)
    }

    private fun addKeyboardPreview(root: LinearLayout) {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(10, 12, 10, 12)
            background = roundedBackground(0xFF171E2B.toInt())
        }
        val rows = listOf(
            listOf("ESC","1","2","3","4","5","6","7","8","9","0","-","=","⌫"),
            listOf("TAB","Q","W","E","R","T","Y","U","I","O","P","[","]","\\"),
            listOf("CAPS","A","S","D","F","G","H","J","K","L",";","'","↵"),
            listOf("SHIFT","Z","X","C","V","B","N","M",",",".","/","SHIFT"),
            listOf("CTRL","FN","WIN","ALT","SPACE","ALT","☰","CTRL")
        )
        rows.forEachIndexed { index, keys ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 2, 0, 2) }
            keys.forEachIndexed { keyIndex, key ->
                val weight = if (key == "SPACE") 4.2f else if (key.length > 3) 1.35f else 1f
                val keyView = TextView(this).apply {
                    text = key; textSize = if (key.length > 3) 8f else 9f
                    gravity = android.view.Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD
                    setTextColor(if ((index + keyIndex) % 4 == 0) 0xFF71F5D0.toInt() else 0xFFDCE5F2.toInt())
                    setBackgroundColor(0xFF293548.toInt()); setPadding(1, 10, 1, 10)
                }
                row.addView(keyView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight).apply { setMargins(2, 2, 2, 2) })
            }
            shell.addView(row)
        }
        root.addView(shell, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 14 })
        root.addView(TextView(this).apply {
            text = "Prévia ilustrativa • controle individual por tecla depende da confirmação do mapa RGB do firmware."
            textSize = 11f; setTextColor(0xFF8190A5.toInt()); setPadding(2, 0, 2, 8)
        })
    }


    private fun roundedBackground(color: Int, radius: Float = 18f): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            setStroke(1, 0xFF263548.toInt())
        }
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
            orientation = LinearLayout.VERTICAL; setPadding(16, 14, 16, 14)
            setBackgroundColor(0xFF151D2A.toInt())
        }
        card.addView(TextView(this).apply {
            text = "NEW SUNNY NS61  •  CONECTADO"; textSize = 14f
            typeface = Typeface.DEFAULT_BOLD; setTextColor(0xFF71F5D0.toInt())
        })
        card.addView(TextView(this).apply {
            text = "SDCINNOVATION  •  USB 36AE:FE61  •  ${device.interfaceCount} interfaces HID"
            textSize = 12f; setTextColor(0xFF9EACC0.toInt()); setPadding(0, 5, 0, 12)
        })
        if (!usbManager.hasPermission(device)) {
            card.addView(Button(this).apply {
                text = "AUTORIZAR ACESSO AO TECLADO"; setOnClickListener { requestUsbPermission(device) }
            })
        } else addRgbControls(device, card)
        list.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 14 })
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
            background = roundedBackground(0xFF172B35.toInt())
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
        effectFeedback = feedback

        panel.addView(TextView(this).apply {
            text = "LIGHTING EFFECTS LAB"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF72E6C1.toInt())
            setPadding(0, 14, 0, 6)
        })
        val effectPreview = EffectPreviewView(this)
        effectPreviewView = effectPreview
        panel.addView(effectPreview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 220
        ).apply { bottomMargin = 8 })
        panel.addView(TextView(this).apply {
            text = "Prévia animada no aplicativo. O envio desses quadros aos LEDs físicos depende da confirmação do modo personalizado e do mapa das 61 posições do NS61."
            textSize = 11f
            setTextColor(0xFF9EACC0.toInt())
            setPadding(0, 2, 0, 8)
        })
        val previewEffects = listOf("Arco-íris", "Ondas", "Coração", "Raios", "Fogo", "Espectro", "Pulso", "Aurora", "Música", "Ondulação")
        previewEffects.chunked(3).forEach { group ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            group.forEach { name ->
                row.addView(Button(this).apply {
                    text = name
                    setOnClickListener { effectPreview.setEffect(name) }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            while (row.childCount < 3) row.addView(TextView(this), LinearLayout.LayoutParams(0, 1, 1f))
            panel.addView(row)
        }
        val audioButton = Button(this).apply {
            text = "SINCRONIZAR PRÉVIA COM ÁUDIO DO CELULAR"
            setOnClickListener {
                if (effectPreview.getAudioStatus() == "Captura de áudio ativa") {
                    effectPreview.stopAudioCapture()
                    text = "SINCRONIZAR PRÉVIA COM ÁUDIO DO CELULAR"
                    feedback.text = "Captura de áudio desligada."
                } else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    val started = effectPreview.startAudioCapture()
                    text = if (started) "DESATIVAR SINCRONIZAÇÃO DE ÁUDIO" else "TENTAR SINCRONIZAR ÁUDIO NOVAMENTE"
                    feedback.text = effectPreview.getAudioStatus()
                    effectPreview.setEffect("Música")
                } else {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 701)
                }
            }
        }
        panel.addView(audioButton)
        panel.addView(TextView(this).apply {
            text = "A captura usa o recurso de áudio do Android (Visualizer). Alguns aparelhos ou aplicativos podem bloquear a captura do áudio reproduzido."
            textSize = 10f
            setTextColor(0xFF8190A5.toInt())
            setPadding(0, 0, 0, 8)
        })
        var mode = 1
        var brightness = 4
        var speed = 2
        var hue = 190
        var saturation = 220
        var value = 255
        var palette = false
        fun applyConfig() {
            feedback.text = writeLightConfig(device, mode, brightness, speed, hue, saturation, value, palette)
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
                value = if (brightness > 0) (cfg[10] * 4 / brightness).coerceIn(0, 255) else 255
                palette = cfg[6] == 0
                feedback.text = writeLightConfig(device, mode, brightness, speed, hue, saturation, value, palette)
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
                    value = if (brightness > 0) (cfg[10] * 4 / brightness).coerceIn(0, 255) else 255
                    palette = cfg[6] == 0
                    feedback.text = "Leitura concluída • modo $mode • brilho $brightness/4 • velocidade $speed/4 • ${if (palette) "paleta RGB" else "cor personalizada"}"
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
        panel.addView(Button(this).apply {
            text = "DIAGNÓSTICO • TABELA RGB INDIVIDUAL (SOMENTE LEITURA)"
            setOnClickListener {
                feedback.text = "Lendo a tabela de cores individuais do controlador..."
                Thread {
                    val result = readPerKeyColorTable(device)
                    runOnUiThread { feedback.text = result }
                }.start()
            }
        })
        panel.addView(Button(this).apply {
            text = "VALIDAR CANAL RGB • PRESERVAR CORES ATUAIS"
            setOnClickListener {
                feedback.text = "Lendo e validando gravação dos mesmos valores RGB, sem trocar modo nem cor..."
                isEnabled = false
                Thread {
                    val (table, readMessage) = readPerKeyColorTableBytes(device)
                    val result = if (table == null) false to "Leitura inicial falhou: $readMessage"
                        else writePerKeyColorTableBulkVerified(device, table)
                    runOnUiThread {
                        feedback.text = result.second
                        isEnabled = true
                    }
                }.start()
            }
        })
        // Diagnóstico reversível: testa uma posição RGB por vez e restaura o valor original.
        var originalLedTable: ByteArray? = null
        var originalLightConfig: IntArray? = null
        var activeTestIndex = -1
        val ledTestStatus = TextView(this).apply {
            text = "Perfil HH-61 identificado: 61 teclas físicas em índices RGB esparsos. Prepare o teste antes de alterar LEDs."
            textSize = 12f
            setTextColor(0xFFFFD58A.toInt())
            setPadding(0, 8, 0, 6)
        }
        panel.addView(TextView(this).apply {
            text = "ENGENHARIA REVERSA • TESTE DE LED INDIVIDUAL"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFF72E6C1.toInt())
            setPadding(0, 14, 0, 4)
        })
        panel.addView(TextView(this).apply {
            text = "Salva a tabela RGB completa e a configuração atuais sem trocar o modo. O teste regrava blocos completos preservando as demais cores e confirma a tabela por releitura. A tecla física só muda se o firmware aceitar o modo atual para controle por tecla."
            textSize = 11f
            setTextColor(0xFF9EACC0.toInt())
            setPadding(0, 0, 0, 6)
        })
        val ledIndexLabel = TextView(this).apply {
            text = "Tecla: ${NS61_KEYS[0].first} • índice ${NS61_KEYS[0].second}"
            textSize = 13f
            setTextColor(0xFFD7DEEA.toInt())
        }
        panel.addView(ledIndexLabel)
        val ledIndexSeek = SeekBar(this).apply {
            max = NS61_KEYS.lastIndex
            progress = 0
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    ledIndexLabel.text = "Tecla: ${NS61_KEYS[progress].first} • índice ${NS61_KEYS[progress].second}"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        panel.addView(ledIndexSeek)
        panel.addView(Button(this).apply {
            text = "PREPARAR TESTE REVERSÍVEL"
            setOnClickListener {
                ledTestStatus.text = "Lendo configuração e salvando as 127 posições RGB do mapa HH-61..."
                isEnabled = false
                Thread {
                    val cfg = readLightConfig(device).first
                    val table = readPerKeyColorTableBytes(device).first
                    if (cfg == null || table == null) {
                        runOnUiThread {
                            ledTestStatus.text = "Não foi possível salvar o estado original. Nenhuma cor individual foi escrita."
                            isEnabled = true
                        }
                    } else {
                        runOnUiThread {
                            originalLightConfig = cfg
                            originalLedTable = table
                            activeTestIndex = -1
                            ledTestStatus.text = "Tabela RGB completa (127 posições) e configuração originais salvas. Perfil HH-61 carregado: 61 teclas em índices esparsos. Você pode testar uma tecla física."
                            isEnabled = true
                        }
                    }
                }.start()
            }
        })
        panel.addView(Button(this).apply {
            text = "TESTE FÍSICO • MODO PERSONALIZADO 16 (HH-61)"
            setOnClickListener {
                val saved = originalLedTable
                val cfg = originalLightConfig
                if (saved == null || cfg == null) {
                    ledTestStatus.text = "Primeiro toque em PREPARAR TESTE REVERSÍVEL para salvar as 127 posições RGB e o modo atual."
                } else {
                    ledTestStatus.text = "Consultando o perfil HH-61: modo personalizado 16 e mapa de teclas NS61..."
                    isEnabled = false
                    Thread {
                        val defaults = applyModeDefaults(device, NS61_CUSTOM_MODE).first
                        var resultMessage = ""
                        var ok = false
                        if (defaults == null) {
                            resultMessage = "O firmware não forneceu os padrões do modo personalizado 16. Nenhuma configuração foi alterada."
                        } else {
                            val modeWrite = writeLightConfigRaw(device, defaults)
                            val modeRead = readLightConfig(device).first
                            if (!modeWrite.first || modeRead == null || modeRead[2] != NS61_CUSTOM_MODE) {
                                resultMessage = "O modo personalizado 16 não foi confirmado. ${modeWrite.second}"
                            } else {
                                val allRed = saved.copyOf()
                                for ((_, keyIndex) in NS61_KEYS) {
                                    val ledOffset = keyIndex * 3
                                    allRed[ledOffset] = 0xFF.toByte()
                                    allRed[ledOffset + 1] = 0x00.toByte()
                                    allRed[ledOffset + 2] = 0x00.toByte()
                                }
                                val tableWrite = writePerKeyColorTableBulkVerified(device, allRed)
                                ok = tableWrite.first
                                resultMessage = if (ok) {
                                    "MODO PERSONALIZADO 16 ATIVADO: 61 teclas físicas do mapa HH-61 receberam vermelho; os 381 bytes da tabela completa foram enviados e relidos. Observe se as teclas ficaram vermelhas. Use RESTAURAR CORES E MODO ORIGINAIS ao terminar."
                                } else {
                                    "Modo 16 selecionado, mas a tabela RGB não foi confirmada: ${tableWrite.second}"
                                }
                            }
                        }
                        runOnUiThread {
                            if (ok) activeTestIndex = -2
                            ledTestStatus.text = resultMessage
                            isEnabled = true
                        }
                    }.start()
                }
            }
        })
        panel.addView(Button(this).apply {
            text = "TESTAR ÍNDICE SELECIONADO EM VERMELHO"
            setOnClickListener {
                val saved = originalLedTable
                if (saved == null) {
                    ledTestStatus.text = "Primeiro toque em PREPARAR TESTE REVERSÍVEL."
                } else {
                    val nextIndex = NS61_KEYS[ledIndexSeek.progress].second
                    ledTestStatus.text = "Restaurando tabela original e testando ${NS61_KEYS[ledIndexSeek.progress].first} (índice $nextIndex)..."
                    Thread {
                        val result = writePerKeyColorBulkVerified(device, nextIndex, 255, 24, 24, saved)
                        runOnUiThread {
                            if (result.first) {
                                activeTestIndex = nextIndex
                                ledTestStatus.text = "Tecla ${NS61_KEYS[ledIndexSeek.progress].first} (índice $nextIndex) gravada e confirmada pela releitura da tabela. Observe a tecla física."
                            } else ledTestStatus.text = result.second
                        }
                    }.start()
                }
            }
        })
        panel.addView(Button(this).apply {
            text = "RESTAURAR CORES E MODO ORIGINAIS"
            setOnClickListener {
                val saved = originalLedTable
                val cfg = originalLightConfig
                if (saved == null || cfg == null) {
                    ledTestStatus.text = "Não há teste preparado nesta sessão."
                } else {
                    ledTestStatus.text = "Restaurando a tabela RGB original e conferindo que a configuração de iluminação permaneceu intacta..."
                    Thread {
                        val tableRestore = writePerKeyColorTableBulkVerified(device, saved)
                        val configRestore = writeLightConfigRaw(device, cfg)
                        val confirmed = readLightConfig(device).first
                        val configRestored = confirmed != null && confirmed.contentEquals(cfg)
                        runOnUiThread {
                            if (tableRestore.first && configRestore.first && configRestored) {
                                activeTestIndex = -1
                                originalLedTable = null
                                originalLightConfig = null
                                ledTestStatus.text = "Tabela RGB e configuração de iluminação originais restauradas e confirmadas."
                            } else {
                                ledTestStatus.text = "Restauração não foi totalmente confirmada: tabela: ${tableRestore.second} Configuração: ${configRestore.second} Leitura final: ${if (configRestored) "igual à original" else "divergente ou sem leitura"}."
                            }
                        }
                    }.start()
                }
            }
        })
        panel.addView(ledTestStatus)
        panel.addView(Button(this).apply {
            text = "DIAGNÓSTICO USB / HID (SOMENTE LEITURA)"
            setOnClickListener {
                ledTestStatus.text = "Lendo descritores, endpoints e respostas brutas do protocolo..."
                isEnabled = false
                Thread {
                    val report = runProtocolDiagnostics(device)
                    runOnUiThread {
                        ledTestStatus.text = report
                        isEnabled = true
                    }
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
        val modeNames = listOf("Desligado", "Constante", "Respiração", "Rotação", "Espectro", "Fluxo lateral", "Explosão", "Fluxo vertical", "Travessia", "Gotas", "Meteoro", "Ondulação apagar", "Ondulação fixa", "Reativo", "Rastro", "Maré", "Personalizado • RGB por tecla")
        val modes = modeNames.mapIndexed { index, name -> name to index }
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
                        palette = false
                        if (mode == 0) mode = 1
                        applyConfig()
                    }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            panel.addView(row)
        }
        panel.addView(Button(this).apply {
            text = "RAINBOW • PALETA RGB DO TECLADO"
            setOnClickListener {
                palette = true
                if (mode == 0) mode = 1
                applyConfig()
            }
        })
        panel.addView(Button(this).apply {
            text = "APLICAR COR / CONFIGURAÇÃO"
            setOnClickListener { applyConfig() }
        })
        card.addView(panel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 14 })
    }

    // Coleta somente leitura: não muda modo, cores, brilho ou firmware.
    private fun runProtocolDiagnostics(device: UsbDevice): String {
        val out = StringBuilder()
        out.appendLine("NS61 • DIAGNÓSTICO USB/HID")
        out.appendLine("VID: 0x%04X • PID: 0x%04X".format(device.vendorId, device.productId))
        out.appendLine("Interfaces: ${device.interfaceCount}")
        for (i in 0 until device.interfaceCount) {
            val intf = device.getInterface(i)
            out.appendLine("IF ${intf.id}: class=${intf.interfaceClass} subclass=${intf.interfaceSubclass} protocol=${intf.interfaceProtocol}")
            for (e in 0 until intf.endpointCount) {
                val ep = intf.getEndpoint(e)
                val dir = if (ep.direction == UsbConstants.USB_DIR_IN) "IN" else "OUT"
                val type = when (ep.type) {
                    UsbConstants.USB_ENDPOINT_XFER_INT -> "INTERRUPT"
                    UsbConstants.USB_ENDPOINT_XFER_BULK -> "BULK"
                    UsbConstants.USB_ENDPOINT_XFER_CONTROL -> "CONTROL"
                    UsbConstants.USB_ENDPOINT_XFER_ISOC -> "ISO"
                    else -> "?"
                }
                out.appendLine("  EP addr=0x%02X %s %s maxPacket=${ep.maxPacketSize} interval=${ep.interval}".format(ep.address, dir, type))
            }
        }
        val baseRequests = listOf(
            "GET_KEYBOARD_CONFIG 0x05" to byteArrayOf(0x06, 0x05),
            "GET_LIGHT 0x0A" to byteArrayOf(0x06, 0x0A),
            "GET_KEY_RGB offset 0 0x13" to byteArrayOf(0x06, 0x13, 58, 0, 0)
        )
        for ((label, bytes) in baseRequests) {
            val command = ByteArray(64)
            bytes.copyInto(command)
            val (response, message) = vendorExchange(device, command)
            out.appendLine("")
            out.appendLine(label)
            out.appendLine("TX: " + command.take(16).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) })
            out.appendLine("RX: " + (response?.take(24)?.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) } ?: "SEM RESPOSTA"))
            if (label.startsWith("GET_LIGHT") && response != null && response.size > 7) {
                out.appendLine("MODO ATUAL (byte 7): " + (response[7].toInt() and 0xFF))
            }
            out.appendLine(message)
        }
        out.appendLine("")
        out.appendLine("GET_MODE_DEFAULTS • VARREDURA SOMENTE LEITURA (0–20)")
        for (modeValue in 0..16) {
            val command = ByteArray(64)
            command[0] = 0x06
            command[1] = 0x16
            command[5] = 0x01
            command[7] = modeValue.toByte()
            val (response, message) = vendorExchange(device, command)
            out.appendLine("Modo $modeValue")
            out.appendLine("TX: " + command.take(8).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) })
            out.appendLine("RX: " + (response?.take(24)?.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) } ?: "SEM RESPOSTA"))
            out.appendLine(message)
        }
        out.appendLine("")
        out.appendLine("Todos os modos 0–20 foram apenas consultados; nenhum foi ativado.")
        out.appendLine("O PID 36AE:FE61 é reconhecido no filtro USB da SDCX, mas o layout e os nomes/capacidades dos modos do NS61 não estão validados.")
        return out.toString()
    }

    private fun findVendorEndpoints(device: UsbDevice): Triple<android.hardware.usb.UsbInterface, android.hardware.usb.UsbEndpoint, android.hardware.usb.UsbEndpoint>? {
        // Prefer interface 2, but do not assume interface numbering is stable across firmware.
        val candidates = (0 until device.interfaceCount).map { device.getInterface(it) }
            .filter { it.interfaceClass == UsbConstants.USB_CLASS_HID }
            .sortedBy { if (it.id == 2) 0 else 1 }
        for (intf in candidates) {
            val endpoints = (0 until intf.endpointCount).map { intf.getEndpoint(it) }
            val input = endpoints.firstOrNull {
                it.direction == UsbConstants.USB_DIR_IN && it.maxPacketSize >= 64 &&
                    (it.type == UsbConstants.USB_ENDPOINT_XFER_INT || it.type == UsbConstants.USB_ENDPOINT_XFER_BULK)
            }
            val output = endpoints.firstOrNull {
                it.direction == UsbConstants.USB_DIR_OUT && it.maxPacketSize >= 64 &&
                    (it.type == UsbConstants.USB_ENDPOINT_XFER_INT || it.type == UsbConstants.USB_ENDPOINT_XFER_BULK)
            }
            if (input != null && output != null) return Triple(intf, input, output)
        }
        return null
    }

    // Envia comandos SDCX sem resposta (por exemplo SET_LIGHT 0x0B).
    // Diferente de GET_* e dos blocos RGB 0x12, SET_LIGHT usa escrita simples.
    private fun vendorSendNoAck(device: UsbDevice, command: ByteArray): Pair<Boolean, String> {
        val endpoints = findVendorEndpoints(device) ?: return false to "Interface HID de configuração com endpoints IN/OUT de 64 bytes não encontrada."
        val connection = usbManager.openDevice(device) ?: return false to "Não foi possível abrir o teclado. Verifique a permissão USB."
        try {
            if (!connection.claimInterface(endpoints.first, true)) return false to "O Android não conseguiu reservar a interface HID de configuração."
            try {
                for (drain in 0 until 8) {
                    val stale = ByteArray(64)
                    val count = connection.bulkTransfer(endpoints.second, stale, stale.size, 25)
                    if (count <= 0) break
                }
                val packet = ByteArray(64)
                command.copyInto(packet, endIndex = minOf(command.size, packet.size))
                val sent = connection.bulkTransfer(endpoints.third, packet, packet.size, 1200)
                return if (sent == 64) true to "Relatório HID enviado sem aguardar ACK (comando sem resposta)."
                else false to "Falha ao enviar relatório HID de 64 bytes (retorno $sent)."
            } finally {
                connection.releaseInterface(endpoints.first)
            }
        } catch (e: Exception) {
            return false to "Erro ao enviar comando HID: ${e.message ?: "desconhecido"}"
        } finally {
            connection.close()
        }
    }

    private fun vendorExchange(device: UsbDevice, command: ByteArray): Pair<ByteArray?, String> {
        val endpoints = findVendorEndpoints(device) ?: return null to "Interface HID de configuração com endpoints IN/OUT de 64 bytes não encontrada."
        val connection = usbManager.openDevice(device) ?: return null to "Não foi possível abrir o teclado. Verifique a permissão USB."
        try {
            if (!connection.claimInterface(endpoints.first, true)) return null to "O Android não conseguiu reservar a interface HID de configuração."
            try {
                // Remove relatórios antigos pendentes antes de iniciar uma nova transação.
                for (drain in 0 until 8) {
                    val stale = ByteArray(64)
                    val count = connection.bulkTransfer(endpoints.second, stale, stale.size, 25)
                    if (count <= 0) break
                }
                val packet = ByteArray(64)
                command.copyInto(packet, endIndex = minOf(command.size, packet.size))
                val sent = connection.bulkTransfer(endpoints.third, packet, packet.size, 1200)
                if (sent != 64) return null to "Falha ao enviar relatório HID de 64 bytes (retorno $sent)."
                var unexpected = ""
                for (attempt in 0 until 8) {
                    val response = ByteArray(64)
                    val count = connection.bulkTransfer(endpoints.second, response, response.size, 900)
                    if (count <= 0) continue
                    val data = response.copyOf(count)
                    val b0 = data.getOrNull(0)?.toInt()?.and(0xFF) ?: -1
                    val b1 = data.getOrNull(1)?.toInt()?.and(0xFF) ?: -1
                    if (b0 == 0xAA && b1 == 0xFA) continue
                    if (b0 == 0xAA && b1 == (command.getOrNull(1)?.toInt()?.and(0xFF) ?: -2)) {
                        return data to "Resposta HID correspondente ao comando 0x%02X.".format(b1)
                    }
                    unexpected = data.take(8).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
                }
                return null to if (unexpected.isNotEmpty())
                    "Nenhuma resposta correspondente a 0x%02X. Último relatório ignorado: %s".format(command.getOrNull(1)?.toInt()?.and(0xFF) ?: 0, unexpected)
                else "O comando foi enviado, mas o teclado não respondeu no tempo limite."
            } finally {
                connection.releaseInterface(endpoints.first)
            }
        } catch (e: Exception) {
            return null to "Erro na comunicação HID: ${e.message ?: "desconhecido"}"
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
            // SDCX wire format: 06 16 00 00 00 01 00 <mode>.
            // The length/type marker and mode byte were previously shifted.
            command[5] = 0x01
            command[7] = modeValue.toByte()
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

    // Lê a memória RGB por tecla sem gravar nada. O mapa físico do NS61
    // ainda não está confirmado; esta sondagem serve apenas para verificar
    // se o firmware responde ao canal de cores individuais.
    private fun readPerKeyColorTable(device: UsbDevice): String {
        val bytes = mutableListOf<Int>()
        val chunkSize = 56
        val expectedBytes = NS61_RGB_SLOT_COUNT * 3
        var offset = 0
        while (offset < expectedBytes) {
            val command = ByteArray(64)
            command[0] = 0x06
            command[1] = 0x13
            command[2] = 58
            command[3] = (offset and 0xFF).toByte()
            command[4] = ((offset shr 8) and 0xFF).toByte()
            val (response, message) = vendorExchange(device, command)
            if (response == null) {
                return "A leitura individual não foi confirmada no deslocamento $offset: $message. Nenhuma cor foi alterada."
            }
            if (response.size < 8 || (response[0].toInt() and 0xFF) != 0xAA) {
                return "O controlador respondeu em formato inesperado à leitura individual. Nenhuma cor foi alterada."
            }
            val take = minOf(chunkSize, expectedBytes - offset, response.size - 8)
            if (take <= 0) {
                return "Resposta sem dados RGB no deslocamento $offset. Nenhuma cor foi alterada."
            }
            for (i in 0 until take) bytes.add(response[8 + i].toInt() and 0xFF)
            offset += take
        }
        if (bytes.size != expectedBytes) {
            return "Leitura parcial: ${bytes.size} de $expectedBytes bytes. Nenhuma cor foi alterada."
        }
        val colors = bytes.chunked(3)
        val nonBlack = colors.count { it.size == 3 && (it[0] != 0 || it[1] != 0 || it[2] != 0) }
        val unique = colors.map { it.joinToString(",") }.distinct().size
        return "Resposta RGB individual recebida: ${colors.size} posições de memória; o perfil HH-61 mapeia ${NS61_KEYS.size} teclas físicas. $nonBlack posições têm cor diferente de preto e há $unique combinações distintas. Nenhuma configuração foi gravada."
    }

    // Leitura bruta da tabela de 61 posições RGB; usada para permitir restauração exata.
    private fun readPerKeyColorTableBytes(device: UsbDevice): Pair<ByteArray?, String> {
        val output = ByteArray(NS61_RGB_SLOT_COUNT * 3)
        var offset = 0
        while (offset < output.size) {
            val command = ByteArray(64)
            command[0] = 0x06
            command[1] = 0x13
            command[2] = 58
            command[3] = (offset and 0xFF).toByte()
            command[4] = ((offset shr 8) and 0xFF).toByte()
            val (response, message) = vendorExchange(device, command)
            if (response == null) return null to message
            if (response.size < 8 || (response[0].toInt() and 0xFF) != 0xAA) {
                return null to "Resposta inesperada ao ler a tabela RGB."
            }
            val take = minOf(56, output.size - offset, response.size - 8)
            if (take <= 0) return null to "A tabela RGB veio vazia no deslocamento $offset."
            for (i in 0 until take) output[offset + i] = response[8 + i]
            offset += take
        }
        return output to "Tabela RGB completa (127 posições) salva em memória."
    }

    // Grava a tabela RGB usando o enquadramento SDCX documentado:
    // 56 bytes de dados por bloco, comprimento 59 (último bloco: dados + 3),
    // offset em bytes e ACK obrigatório antes do próximo bloco.
    private fun writePerKeyColorTableBulkVerified(device: UsbDevice, table: ByteArray): Pair<Boolean, String> {
        if (table.size != NS61_RGB_SLOT_COUNT * 3) return false to "Tabela RGB inválida: esperado ${NS61_RGB_SLOT_COUNT * 3} bytes."
        var offset = 0
        while (offset < table.size) {
            val count = minOf(56, table.size - offset)
            val command = ByteArray(64)
            command[0] = 0x06
            command[1] = 0x12
            command[2] = (count + 3).toByte()
            command[3] = (offset and 0xFF).toByte()
            command[4] = ((offset shr 8) and 0xFF).toByte()
            for (i in 0 until count) command[8 + i] = table[offset + i]
            val (ack, message) = vendorExchange(device, command)
            if (ack == null) return false to "Bloco RGB no deslocamento $offset não confirmado: $message"
            if (ack.size < 2 || (ack[0].toInt() and 0xFF) != 0xAA || (ack[1].toInt() and 0xFF) != 0x12) {
                val hex = ack.take(8).joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }
                return false to "ACK inesperado no bloco RGB $offset: $hex"
            }
            offset += count
        }
        val (readBack, readMessage) = readPerKeyColorTableBytes(device)
        if (readBack == null) return false to "Blocos enviados, mas a releitura falhou: $readMessage"
        return if (readBack.contentEquals(table)) {
            true to "Canal RGB validado: ${(table.size + 55) / 56} blocos reconhecidos e ${table.size} bytes confirmados por releitura. As cores foram preservadas."
        } else {
            false to "O teclado respondeu aos blocos, mas a tabela relida divergiu dos ${table.size} bytes enviados."
        }
    }

    // Atualiza uma única posição sem apagar as outras: altera a cópia da tabela
    // original e reenvia todos os blocos completos, incluindo os bytes adjacentes.
    private fun writePerKeyColorBulkVerified(
        device: UsbDevice, index: Int, red: Int, green: Int, blue: Int, baseTable: ByteArray
    ): Pair<Boolean, String> {
        if (index !in 0 until NS61_RGB_SLOT_COUNT) return false to "Índice fora do intervalo 0–${NS61_RGB_SLOT_COUNT - 1}."
        if (baseTable.size != NS61_RGB_SLOT_COUNT * 3) return false to "Tabela original inválida; operação cancelada."
        val updated = baseTable.copyOf()
        val offset = index * 3
        updated[offset] = red.coerceIn(0, 255).toByte()
        updated[offset + 1] = green.coerceIn(0, 255).toByte()
        updated[offset + 2] = blue.coerceIn(0, 255).toByte()
        val result = writePerKeyColorTableBulkVerified(device, updated)
        return if (result.first) true to "Tabela RGB gravada e relida; índice $index = ${red.coerceIn(0,255)},${green.coerceIn(0,255)},${blue.coerceIn(0,255)}. A posição física ainda não está mapeada."
            else result
    }

    // O comando 06 14 escreve uma única cor e, conforme o protocolo SDCX,
    // não possui resposta. Por isso não usamos vendorExchange (que aguarda ACK).
    private fun writeSingleKeyColor(device: UsbDevice, index: Int, red: Int, green: Int, blue: Int): Pair<Boolean, String> {
        if (index !in 0 until NS61_RGB_SLOT_COUNT) return false to "Índice fora do intervalo 0–${NS61_RGB_SLOT_COUNT - 1}."
        val endpoints = findVendorEndpoints(device) ?: return false to "Interface RGB 2 ou endpoints de 64 bytes não encontrados."
        val connection = usbManager.openDevice(device) ?: return false to "Não foi possível abrir o teclado."
        try {
            if (!connection.claimInterface(endpoints.first, true)) return false to "Não foi possível reservar a interface RGB."
            try {
                val packet = ByteArray(64)
                val offset = index * 3
                packet[0] = 0x06
                packet[1] = 0x14
                packet[2] = 0x03
                packet[3] = (offset and 0xFF).toByte()
                packet[4] = ((offset shr 8) and 0xFF).toByte()
                packet[8] = red.coerceIn(0, 255).toByte()
                packet[9] = green.coerceIn(0, 255).toByte()
                packet[10] = blue.coerceIn(0, 255).toByte()
                val sent = connection.bulkTransfer(endpoints.third, packet, packet.size, 1200)
                return if (sent == 64) true to "Cor enviada para o índice $index." else false to "Falha ao enviar cor individual (retorno $sent)."
            } finally {
                connection.releaseInterface(endpoints.first)
            }
        } catch (e: Exception) {
            return false to "Erro ao escrever cor individual: ${e.message ?: "desconhecido"}"
        } finally {
            connection.close()
        }
    }

    private fun applyModeDefaults(device: UsbDevice, mode: Int): Pair<IntArray?, String> {
        val command = ByteArray(64)
        command[0] = 0x06
        command[1] = 0x16
        // SDCX wire format: 06 16 00 00 00 01 00 <mode>.
        command[5] = 0x01
        command[7] = mode.coerceIn(0, 16).toByte()
        val (response, message) = vendorExchange(device, command)
        if (response == null) return null to message
        if (response.size < 16 || (response[0].toInt() and 0xFF) != 0xAA) {
            return null to "O firmware não retornou os padrões do modo solicitado."
        }
        val cfg = IntArray(11) { response.getOrElse(5 + it) { 0 }.toInt() and 0xFF }
        cfg[2] = mode.coerceIn(0, 16)
        return cfg to "Padrões do modo consultados no firmware."
    }

    // Grava os 11 bytes exatos retornados por GET_LIGHT/GET_MODE_DEFAULTS.
    // Isso evita reconstruir parcialmente a configuração e permite restaurar o modo original.
    private fun writeLightConfigRaw(device: UsbDevice, config: IntArray): Pair<Boolean, String> {
        if (config.size != 11) return false to "Configuração RGB inválida: esperado 11 bytes."
        val packet = ByteArray(64)
        packet[0] = 0x06
        packet[1] = 0x0B
        packet[2] = 0x0B
        for (i in 0 until 11) packet[5 + i] = config[i].coerceIn(0, 255).toByte()
        val (sent, message) = vendorSendNoAck(device, packet)
        if (!sent) return false to message
        val (readBack, readMessage) = readLightConfig(device)
        if (readBack == null) return false to "Configuração enviada, mas a releitura falhou: $readMessage"
        return if (readBack.contentEquals(config)) true to "Configuração de iluminação confirmada por releitura."
        else false to "A configuração relida divergiu dos 11 bytes enviados."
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

    private fun writeLightConfig(device: UsbDevice, mode: Int, brightness: Int, speed: Int, hue: Int, saturation: Int, value: Int, palette: Boolean = false): String {
        val packet = ByteArray(64)
        packet[0] = 0x06; packet[1] = 0x0B; packet[2] = 0x0B
        packet[5] = 0x01; packet[6] = 0x00
        packet[7] = mode.coerceIn(0, 16).toByte()
        packet[8] = brightness.coerceIn(0, 4).toByte()
        packet[9] = speed.coerceIn(0, 4).toByte()
        packet[10] = 0x00
        packet[11] = if (mode == 0 || palette) 0x00 else 0x01
        packet[12] = 0x00
        packet[13] = hue.coerceIn(0, 255).toByte()
        packet[14] = saturation.coerceIn(0, 255).toByte()
        // O firmware SDCX combina brilho e valor HSV. Sem esta escala,
        // o controle de brilho aparenta não fazer diferença.
        val scaledValue = if (brightness <= 0) 0 else (value.coerceIn(0, 255) * brightness / 4)
        packet[15] = scaledValue.coerceIn(0, 255).toByte()
        val (sent, message) = vendorSendNoAck(device, packet)
        if (!sent) return message
        val (actual, readMessage) = readLightConfig(device)
        if (actual == null) return "Comando enviado, mas não foi possível confirmar a configuração: $readMessage"
        val modeOk = actual[2] == mode
        val brightnessOk = actual[3] == brightness
        val paletteOk = (actual[6] == 0) == (mode == 0 || palette)
        return if (modeOk && brightnessOk && paletteOk) {
            "Confirmado pelo NS61 • modo $mode • brilho $brightness/4 • ${if (palette) "paleta RGB" else "cor única"}."
        } else {
            "O NS61 respondeu, mas a leitura divergiu: modo ${actual[2]}, brilho ${actual[3]}/4, paleta ${if (actual[6] == 0) "RGB" else "cor única"}. Confira a compatibilidade deste modo."
        }
    }

    private fun requestUsbPermission(device: UsbDevice) {
        val intent = Intent(permissionAction).setPackage(packageName)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        val pendingIntent = PendingIntent.getBroadcast(this, device.deviceId, intent, flags)
        usbManager.requestPermission(device, pendingIntent)
        status.text = "Aguardando autorização USB..."
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 701) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                effectPreviewView?.startAudioCapture()
                effectPreviewView?.setEffect("Música")
                effectFeedback?.text = effectPreviewView?.getAudioStatus() ?: "Captura indisponível."
            } else {
                effectFeedback?.text = "Permissão de microfone/áudio negada. A prévia continua funcionando sem sincronização."
            }
        }
    }

    override fun onDestroy() {
        effectPreviewView?.stopAudioCapture()
        super.onDestroy()
        unregisterReceiver(permissionReceiver)
    }

    private fun Int.hex4() = toString(16).uppercase().padStart(4, '0')
    private fun Int.hex2() = toString(16).uppercase().padStart(2, '0')
}
