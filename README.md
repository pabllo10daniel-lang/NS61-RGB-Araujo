# NS61 RGB Araujo

Aplicativo Android nativo para identificar o teclado New Sunny NS61 conectado por USB, inclusive através de hubs USB e em aparelhos com Samsung DeX.

## Estado atual

Versão inicial de diagnóstico USB. O aplicativo lista dispositivos, VID/PID, classes, interfaces e endpoints, e solicita permissão USB ao Android. **Ainda não controla efeitos RGB**: o protocolo do NS61 precisa ser identificado primeiro.

## Compilar

Requisitos: JDK 17 e Android SDK 35.

```bash
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Segurança

O app não envia relatórios HID, comandos RGB desconhecidos nem grava firmware. A etapa atual é somente identificação e autorização USB.
