| [English](README.md) | **Português(Brasil)**

# WaEnhancer

<div align="center">
  <p><strong>WaEnhancer é um módulo Zygisk independente que melhora sua experiência no WhatsApp.</strong></p>
  <p><strong>Aviso:</strong> Este módulo é destinado apenas para fins educacionais. Você pode ter problemas com sua conta do WhatsApp, incluindo risco de banimento! Use por sua conta e risco.</p>
  <p>O WaEnhancer está em desenvolvimento ativo, então bugs e falhas podem ocorrer. Se encontrar algum problema, por favor <a href="https://github.com/BhargavPalan/WaEnhancerZygisk/issues">abra um issue</a>.</p>
</div>

## Principais Funcionalidades
<details closed>
  <summary>Privacidade</summary>

- `Ocultar Tag de Encaminhado`
- `Remover Limite de Encaminhamento`
- `Desativar Limite de Chats Fixados`
- `Congelar Última Visualização`
- `Ocultar Visualização de Status`
- `Ocultar Tiques Azuis`
- `Ocultar Visualização Única e Áudio Visto`
- `Ocultar Entregue`
- `Ocultar Digitando`
- `Ocultar Gravando Áudio`
- `Desativar Visualização Única`
- `Enviar Tiques Azuis ao Responder`
- `Excluir para todos em todas as mensagens`
- `Mostrar Histórico de Mensagens Editadas`
- `Remover Botão Ver Mais`
- `Anti Revogação de Status`
- `Anti Revogação de Mensagem`
- `Anti Mensagens Desaparecendo`
- `Privacidade Personalizada por Contato`
- `Modo Fantasma`
- `Sempre Online`
- `Privacidade e Bloqueio de Chamadas`
- `Informações de Chamadas`
- `Lista Branca/Lista Negra de Contatos para Chamadas`
- `Pesquisa Global`
- `Recuperar Mensagens Apagadas`
</details>

<details closed>
  <summary>Tela Inicial</summary>

- `Mostrar Nome`
- `Mostrar Biografia`
- `Mostrar Botão Não Perturbe`
- `Separar Grupos`
- `Ocultar Chats Arquivados`
- `Mostrar Ponto Online na Lista de Conversas`
- `Remover Recomendações de Canais`
- `Ocultar Abas na Tela Inicial`
- `Ativar IGStatus na Tela Inicial`
- `Filtrar Chats`
- `Papel de Parede na Tela Inicial`
- `Mostrar Ícone de Transmissão de Chat`
- `Animações de Lista`
- `Desativar Canais`
</details>  

<details closed>
  <summary>Geral</summary>

- `Hora no Formato de 12 Horas`
- `Segundos na marcação de Tempo`
- `Contorno dos Botões`
- `Ícones do Menu`
- `Ícones Contornados`
- `Novo Estilo de Configurações`
- `Seleção de Modo de Tema`
- `Modo Leve`
- `Forçar Inglês`
- `Spoofer de Bootloader`
- `Automação com Tasker`
- `Mostrar Toast ao Contato Ficar Online`
- `Toast ao Excluir Mensagem`
- `Toast ao Visualizar Mensagem`
- `Integração com Google Tradutor`
- `Clique Duplo para Reagir`
- `Emoji de Reação Personalizado`
- `Desativar Status Automático`
- `Ativar Copiar Status`
- `Toast ao Visualizar Status`
</details>

<details closed>
  <summary>Mídia</summary>

- `Baixar Status`
- `Baixar Visualização Única`
- `Vídeos em Qualidade HD`
- `Imagens em Qualidade HD`
- `Enviar vídeos em 60FPS`
- `Enviar vídeos na resolução original`
- `Aumentar Limite de Tamanho de Vídeo`
- `Desativar Sensor de Áudio (Proximidade)`
- `Transcrição de Áudio`
- `Controle de Velocidade de Notas de Voz`
- `Enviar Áudio como Nota de Voz/Áudio`
- `Ativar Pré-visualização de Mídia`
- `Local de Download Personalizado`
- `Forçar Restauração de Backup na Nuvem`

</details>

<details closed>
  <summary>Personalização</summary>

- `Personalização de Cores`
   - `Cor Primária`
   - `Cor Secundária`
   - `Cor de Fundo`
- `Personalização de Cores das Bolhas`
   - `Cor da Bolha Esquerda`
   - `Cor da Bolha Direita`
- `Configurações de Papel de Parede e Transparência`
- `Ocultar Abas`
- `Filtros e Temas Personalizados`
- `Temas CSS Personalizados` ([guia de personalização](docs/Theme.md))
- `DPI Personalizado`
- `Gerenciador de Temas`
- `Emojis Animados`
- `Nova Interface do Menu de Contexto`
- `Mostrar Ícone de Admin no Grupo`
- `Menu com Ícones`
- `Personalização de Estilo de Status`
- `Interface de Status Antiga`
- `Cores Personalizadas para Texto de Status`
</details>

<details closed>
  <summary>Outros</summary>

- `Seleção do Tipo de Chamada`
- `Confirmação para Enviar Figurinhas`
- `Desativar Emojis Padrão`
- `Marcação em Mensagens Copiadas`
</details>

## Instalação

### Zygisk (Magisk, ZygiskNext, ReZygisk, KernelSU, FinaSU FolkZygisk, etc.)
O WaEnhancer é um **módulo Zygisk independente** e não requer LSPosed, Xposed ou YukiHook. Funciona com qualquer gerenciador compatível com Zygisk:

1. Certifique-se de que seu dispositivo está com root e tem um gerenciador compatível com Zygisk:
   * [Magisk](https://github.com/topjohnwu/Magisk) com Zygisk ativado
   * [ZygiskNext](https://github.com/ZygiskNext/ZygiskNext)
   * [ReZygisk](https://github.com/ReZygisk/ReZygisk)
   * [KernelSU](https://kernelsu.org/) (modo Zygisk)
   * [FinaSU](https://github.com/LyraVoid/FinaSU) (motor FolkZygisk embutido)
2. Escolha e baixe um dos ZIPs Zygisk na página de [Releases](https://github.com/BhargavPalan/WaEnhancerZygisk/releases) ou na aba [Actions](https://github.com/BhargavPalan/WaEnhancerZygisk/actions):
   * `WaEnhancer-WhatsApp-*-zygisk.zip` — ativa apenas o WhatsApp.
   * `WaEnhancer-Business-*-zygisk.zip` — ativa apenas o WhatsApp Business.
   * `WaEnhancer-*-zygisk.zip` — ativa WhatsApp e WhatsApp Business.
3. Instale o ZIP como módulo no seu gerenciador Zygisk (por exemplo: app do Magisk -> Módulos -> Instalar do armazenamento -> selecione o ZIP).
4. O instalador instala automaticamente o APK do WaEnhancer correspondente incluído em `apk/`. Não é necessário extrair nem instalar manualmente.
5. Ative o módulo e reinicie. O WhatsApp será aprimorado na próxima inicialização.

Cada ZIP do módulo contém `module.prop`, a biblioteca nativa Zygisk de cada ABI em `zygisk/`, os arquivos dex do módulo e o APK correspondente em `apk/`.

### Releases e tags
As releases são publicadas a partir de tags no formato `v<versão>` iguais a `moduleVersion` em `app/build.gradle.kts` (por exemplo `v1.7.2`). Enviar essa tag executa o workflow de release e publica os APKs e as três variantes de ZIP Zygisk na página de [Releases](https://github.com/BhargavPalan/WaEnhancerZygisk/releases). O verificador de atualizações do app lê a release mais recente e usa a maior tag de versão como alternativa quando não existe release.
### O que é instalado
Os APKs são estritamente o app de configurações/módulo do WaEnhancer, **não** um aplicativo WhatsApp modificado. Todas as modificações são feitas dinamicamente na memória do WhatsApp no seu dispositivo.

## Proteção contra bootloop

O WaEnhancer mantém um contador de tentativas de boot no diretório do módulo e o incrementa no `post-fs-data` antes de o módulo ser carregado. Quando o Android termina de iniciar (`sys.boot_completed=1`), o `service.sh` limpa o contador. Se três tentativas seguidas não concluírem o boot, ou o `system_server` reiniciar três vezes no mesmo boot, o módulo cria `.wae_safe` e `disable` e permanece inativo.

Arquivos de estado em `/data/adb/modules/com.wmods.wppenhacer/`:

| Arquivo | Significado |
| --- | --- |
| `.wae_boot_count` | contador da tentativa de boot atual |
| `.wae_framework_restarts` | reinícios do `system_server` detectados no boot atual |
| `.wae_guard.log` | eventos da proteção de boot |
| `.wae_safe` | marcador de modo seguro: o módulo fica inativo |
| `disable` | flag do gerenciador: o módulo não é carregado |

Recuperação: reinstale o ZIP do módulo ou apague `disable`, `.wae_safe`, `.wae_boot_count`, `.wae_framework_restarts` e `.wae_guard.log` de `/data/adb/modules/com.wmods.wppenhacer/` e reinicie.

## Diagnóstico

- Toque no botão **Ação** do módulo no KernelSU/FinaSU/APatch/Magisk para ver o estado do módulo, o log da proteção de boot e os logs recentes do WaEnhancer.
- Execute `su -c sh /data/adb/modules/com.wmods.wppenhacer/report.sh` para gerar um relatório de diagnóstico em `/data/local/tmp/WaEnhancer-report-*.txt`. Copie com `adb pull <caminho>` e revise antes de compartilhar.
- Os logs do módulo usam a tag `WaEnhancer` do logcat e também são gravados pelo `service.sh` em `/data/adb/modules/com.wmods.wppenhacer/wae.log` (com rotação para `wae.old.log` do boot anterior), sobrevivendo a buffers pequenos do logcat.

## Compilando a partir do código-fonte

Requisitos: JDK 21, Android SDK com a plataforma 37 e NDK 28.2.13676358, e Git com os submódulos nativos inicializados.

```bash
git clone --recursive https://github.com/BhargavPalan/WaEnhancerZygisk.git
cd WaEnhancerZygisk
./gradlew :app:packageZygiskModule :app:testWhatsappDebugUnitTest
```

Defina `ANDROID_HOME` ou crie `local.properties` com `sdk.dir=/caminho/para/android-sdk` se o Gradle não encontrar o SDK. Builds de release exigem assinatura: defina `androidStoreFile`, `androidStorePassword`, `androidKeyAlias` e `androidKeyPassword` em `gradle.properties` ou como variáveis de ambiente `ORG_GRADLE_PROJECT_*`. Builds de release falham quando a assinatura não está configurada e nunca usam a chave de depuração como fallback. Os workflows de release também exigem os secrets `KEY_STORE`, `KEY_STORE_PASSWORD`, `ALIAS` e `KEY_PASSWORD`.

Arquivos gerados:
* `app/build/outputs/zygisk/` - as três variantes de ZIP Zygisk para instalação.
* `app/build/outputs/apk/whatsapp/release/` e `app/build/outputs/apk/business/release/` - os APKs do módulo.

## Suporte
Se você encontrar algum problema ou tiver dúvidas sobre o WaEnhancer, por favor [abra um issue](https://github.com/BhargavPalan/WaEnhancerZygisk/issues) ou [visite a comunidade no Telegram](https://t.me/waenhancer).

## Licença
Este projeto está licenciado sob a **GNU General Public License v3.0 (GPL-3.0)** - veja o arquivo [LICENSE](LICENSE) para mais detalhes.

**Aviso importante para forks e obras derivadas:**
Esta é uma licença copyleft forte. Qualquer obra derivada, fork ou software compilado junto com este código (incluindo via submódulos Git) **deve** também ser open-source e distribuído sob os mesmos termos da GPL-3.0. Tentar usar este código para criar modificações proprietárias, de código fechado ou comercializadas sem liberar o código-fonte completo viola diretamente os direitos autorais e os termos da GPL-3.0.

## Créditos

O WaEnhancer Zygisk é baseado no projeto original [WaEnhancer](https://github.com/Waenhancer-Dev/WaEnhancer), criado por [Dev4Mod](https://github.com/Dev4Mod) e seus contribuidores, adaptado como um módulo Zygisk independente.

Projetos adicionais usados pelo WaEnhancer:
* Spoofer de Bootloader - [chiteroman](https://github.com/chiteroman)
* Patch Core do Framework LSPosed - [LSPosed](https://github.com/LSPosed)
* Cliente e Servidor Bridge - [rhunk](https://github.com/rhunk/)

---

**Nota**: Por favor, use o WaEnhancer de forma responsável e em conformidade com os termos e condições dos aplicativos que você está modificando. O uso indevido desta ferramenta pode levar a consequências legais.
