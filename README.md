# NS61 RGB Araujo

Aplicativo Android nativo para identificar o teclado New Sunny NS61 conectado por USB, inclusive através de hubs USB e em aparelhos com Samsung DeX.

## Estado atual

Versão 0.5.0 de diagnóstico USB. Além de listar dispositivos, VID/PID, classes, interfaces e endpoints, solicitar permissão USB e compartilhar descritores brutos, o app agora tenta ler os HID Report Descriptors de cada interface por requisição USB padrão GET_DESCRIPTOR (somente leitura). Os dados são exibidos e podem ser compartilhados para análise. **Ainda não controla efeitos RGB**: o protocolo do NS61 precisa ser identificado primeiro.

## Compilar

Requisitos: JDK 17 e Android SDK 35.

```bash
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Segurança

O app não envia relatórios HID, comandos RGB desconhecidos nem grava firmware. A etapa atual é somente identificação e autorização USB.
