# NS61 RGB Araujo

Aplicativo Android nativo para identificar e controlar a iluminação do teclado New Sunny NS61 conectado por USB, inclusive através de hubs USB e em aparelhos com Samsung DeX.

## Estado atual — versão 1.6

O aplicativo identifica o teclado pelo VID:PID `36AE:FE61` e utiliza a interface HID proprietária 2 para consultar e alterar configurações RGB globais por relatórios de 64 bytes.

A versão 1.6 amplia o diagnóstico HID somente de leitura: registra a configuração atual e consulta individualmente os presets 0–20, exibindo as respostas brutas completas para identificar diferenças de firmware. A versão 1.5 adicionou descoberta de endpoints por capacidade e validação estrita de respostas. A versão 1.3 adicionava um teste reversível de escrita RGB individual (com salvamento da tabela original e restauração da posição testada e do modo anterior). A versão 1.2 corrige a renderização da prévia animada do arco-íris e adiciona uma animação demonstrativa para o modo Música quando o Android não fornece sinal ao recurso Visualizer. A prévia de efeitos é executada na tela do aplicativo; ela ainda não envia quadros RGB individuais ao teclado.

## Controles e diagnósticos

- Consulta da configuração RGB atual.
- Controles globais de modo, brilho, velocidade e cor.
- Consulta somente leitura dos modos que respondem ao firmware (0–20), com bytes brutos para comparação.
- Consulta somente leitura da tabela de cores RGB individuais.
- Prévia visual: arco-íris, ondas, coração, raios, fogo, espectro, pulso, aurora, música e ondulação.
- Tentativa de sincronização da prévia com o áudio usando Android Visualizer.

## Estado da implementação física dos efeitos

O protocolo SDCX/SDINNOVATION é compartilhado por vários dispositivos, mas os modos, as capacidades e o mapa de LEDs podem variar entre modelos. O NS61 (36AE:FE61) ainda não tem um mapa de 61 LEDs validado fisicamente neste projeto.

A leitura anterior retornou 61 posições de cor, mas isso não confirma a correspondência entre índices e teclas físicas. Também não confirma que o firmware aceite escrita de cores por tecla ou qual modo personalizado libera esse controle. Por segurança, a aplicação não envia quadros experimentais de cor individual até que esses pontos sejam confirmados no NS61 real.

## Limitações conhecidas

- Os efeitos do painel Lighting Effects Lab são prévias na tela, não efeitos já aplicados aos LEDs físicos.
- A sincronização de áudio depende das permissões e das restrições de captura do Android e do aplicativo que reproduz o som.
- A etapa de assinatura permanente ainda não está configurada; o workflow atual gera um APK debug instalável, distribuído como artefato temporário do GitHub Actions.

## Compilar

Requisitos: JDK 17 e Android SDK 35.

```bash
gradle --no-daemon :app:assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Segurança

O aplicativo não implementa atualização de firmware, bootloader nem restauração de fábrica. Não envie comandos de bootloader nem faça varreduras de comandos de escrita desconhecidos. Os diagnósticos de modos e da tabela RGB individual são somente leitura.
