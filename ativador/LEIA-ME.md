# Ativador UniTV Free v1.1

Nova versão do `ativadorUniTVFree.apk` (pacote `com.unitv.configactivator`, mesmo do original).

## O que mudou
- **Não precisa mais renomear o arquivo baixado.** O gerador baixa algo como
  `CONFIG_20261221_1234.config`; o app encontra sozinho o `*.config` **mais recente**
  na pasta Download, mostra nome/data/tamanho na tela e, com um toque em **Ativar agora**,
  grava a cópia como `armazenamento interno / Android/.config`.
- Botão secundário continua existindo para **selecionar o arquivo manualmente**
  (aceita qualquer nome terminado em `.config`).
- Antes de substituir, guarda o anterior em `Android/.config.bak` e escreve via
  `.config.tmp` (se algo falhar no meio, o original não fica corrompido).
- O arquivo baixado **não é apagado**.

## Instalação (importante: assinatura nova)
Este APK foi assinado com uma chave nova, diferente da do APK antigo (a chave original
não estava no repositório). Por isso o Android **não aceita instalar por cima**:
1. Desinstale o ativador antigo do aparelho/TV box.
2. Instale este `ativadorUniTVFree.apk` (permita "instalar de fontes desconhecidas" se pedir).
3. Na primeira abertura em Android 11+, ele pede **"Acesso a todos os arquivos"** —
   é necessário para ler a pasta Download e escrever em `Android/.config`. Ative e volte ao app.
   Em Android 10 ou anterior, é a permissão normal de armazenamento.

## Substituir no GitHub
Substitua `apps/ativadorUniTVFree.apk` do repo `unitv-config` por este arquivo e commite.
**Não suba o `ativador.keystore`** — ele é a chave de assinatura das próximas versões;
guarde-o em local seguro. Quem tiver a chave pode assinar "atualizações" do app.

## Código-fonte e recompilar
- `src/com/unitv/configactivator/MainActivity.java` — app inteiro, UI programática, sem dependências.
- `AndroidManifest.xml` — permissões e versão (1.1, versionCode 2).
- `compilar.sh` — compila sem Gradle/Android Studio. Precisa na pasta `tools/`:
  JDK 17 (Temurin), build-tools 34 (pasta `android-14/`) e platform 34 (pasta `android-34/`),
  baixáveis de adoptium.net e dl.google.com/android/repository/
  (`build-tools_r34-linux.zip`, `platform-34-ext7_r03.zip`).
  Fluxo: `javac` → `d8` → `aapt2 link` → `zipalign` → `apksigner` (usa o `ativador.keystore`).

## Por que não fazer isso no navegador?
Não dá de forma confiável no Android: o navegador roda em sandbox e não escreve em
`Android/.config` na raiz do armazenamento; a File System Access API
(`showDirectoryPicker` etc.) não é suportada no Chrome para Android. Por isso o caminho
é o APK — que é justamente o que este app faz com um toque.
