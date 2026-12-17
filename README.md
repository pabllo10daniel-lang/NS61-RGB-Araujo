# NS61 RGB Araujo

Aplicativo Android nativo para identificar e controlar a iluminação do teclado New Sunny NS61 conectado por USB, inclusive através de hubs USB e em aparelhos com Samsung DeX.

## Estado atual — versão 0.6.0

A versão 0.6.0 adiciona uma primeira central RGB para o dispositivo identificado como VID:PID `36AE:FE61`. O painel permite consultar a configuração de iluminação e enviar configurações globais de modo, brilho, velocidade e cor pela interface HID proprietária 2 (relatórios de 64 bytes).

Os modos e o protocolo foram implementados com base na documentação pública do projeto SDCX / SDINNOVATION. O identificador USB é reconhecido pela família de dispositivos, mas este modelo específico ainda não foi validado fisicamente. Portanto, a comunicação e cada efeito precisam ser confirmados no teclado real. O app informa se o Android conseguiu enviar o relatório e receber uma resposta.

## Controles incluídos

- Consulta da configuração RGB atual.
- Modos: desligado, fixo, respiração, ao pressionar, maré e personalizado.
- Brilho e velocidade em níveis de 0 a 4.
- Cores predefinidas.
- Diagnóstico USB e leitura dos descritores HID.

## Limitações conhecidas

- A versão atual controla configurações globais de iluminação. Controle individual por tecla ainda não está habilitado porque o mapa de teclas do NS61 não foi validado.
- O protocolo é documentado para a família SDCX / SDINNOVATION, mas o NS61 (36AE:FE61) ainda precisa de confirmação em hardware.
- A assinatura permanente de release não está configurada; o workflow gera APK debug instalável.

## Compilar

Requisitos: JDK 17 e Android SDK 35.

```bash
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Segurança

O aplicativo não implementa atualização de firmware, bootloader nem restauração de fábrica. Os comandos enviados são limitados à configuração RGB global documentada. Faça alterações de iluminação pelo painel e confirme o resultado no teclado.
