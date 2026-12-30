# Zip Rar Extractor

Aplicativo Android nativo em **Kotlin** e **Jetpack Compose** para abrir, inspecionar, extrair e compactar arquivos localmente no dispositivo — rápido, direto e 100% offline.

## Principais recursos

- **Interface limpa e objetiva**: cards de operação em destaque (`extrair de downloads`, `extrair de outra pasta`, `compactar arquivos`, `compactar pastas`) e atalho para fotos e vídeos via **Android Photo Picker**.
- **Zero permissões invasivas**: usa **Storage Access Framework (SAF)** e **Photo Picker** do sistema, sem exigir acesso amplo ao armazenamento.
- **Inspetor de pacotes completo**: navegação por pastas com breadcrumb, busca instantânea, filtros por tipo, alternância entre lista e grade, seleção múltipla e extração seletiva.
- **Estúdio de compactação**: escolha de nível de compressão para ZIP (`Rápido`, `Padrão`, `Máximo`), deduplicação automática de nomes repetidos e proteção contra caminhos inválidos (*Zip-Slip*).
- **Compartilhamento e abertura direta**: integração via `FileProvider` para enviar arquivos extraídos ou pacotes criados para outros apps.
- **Histórico local**: registro de operações recentes armazenado em **Room**, com abertura rápida e limpeza.
- **Temas e responsividade**: suporte a tema Claro, Escuro e Sistema, com `NavigationRail` automático em telas largas/tablets.

## Formatos suportados

| Nível de suporte | Formatos |
| --- | --- |
| **Extrair e Criar (13)** | `ZIP`, `7Z`, `TAR.GZ`, `TAR.BZ2`, `TAR.XZ`, `TAR`, `CPIO`, `AR`, `GZ`, `BZ2`, `XZ`, `LZMA`, `LZ4` |
| **Somente Extrair (2)** | `RAR` *(v2/v3/v4 sem senha)*, `ISO` *(ISO 9660 / Joliet)* |
| **Planejados (3)** | `CAB`, `LZIP`, `LZOP` *(exibidos como informativos)* |

## Otimizações aplicadas

- Buffers de leitura e escrita unificados em **128 KB** com descarregamento garantido de streams em todas as operações.
- Progresso suave com throttling para evitar travamentos na UI em arquivos grandes e cancelamento imediato via coroutines.
- Leitura do diretório central de ZIPs via `ZipFile` para tamanhos e metadados reais.
- Detecção por *magic bytes* para arquivos sem extensão (`ZIP`, `7Z`, `RAR`, `TAR`, `GZ`, `BZ2`, `XZ`, `LZ4`, `AR`, `CPIO` e `ISO`).
- Remoção de dependências e imagens não utilizadas (~1,5 MB economizados nos recursos).
- **R8 minification** e **resource shrinking** ativados no build de `release` com regras ProGuard configuradas.

## Tecnologias

- **Kotlin** + **Coroutines & Flow**
- **Jetpack Compose** + **Material 3**
- **Room** (histórico local)
- **Apache Commons Compress** (`1.21`) + **Tukaani XZ** (`1.9`) + **junrar** (`7.5.5`) + **IsoReader** próprio em Kotlin
- **Robolectric** + **JUnit** (testes locais na JVM)

## Como executar testes e compilar

```bash
# Executar todos os testes unitários e Robolectric
./gradlew :app:testDebugUnitTest
```

> **Releases automáticos no GitHub:** o workflow `.github/workflows/android-ci.yml` usa diretamente o Android SDK pré-instalado do Ubuntu com **JDK 21** (sem depender de `setup-android`), executa todos os testes e publica na aba **Releases**. Para gerar a versão estável assinada (`APK` + `AAB` otimizados com R8), adicione em *Settings → Secrets and variables → Actions* os segredos `RELEASE_KEYSTORE_BASE64` (keystore com alias `upload`), `STORE_PASSWORD` e `KEY_PASSWORD`. Sem esses segredos, o pipeline publica um APK `Debug` instalável como fallback.

## Estrutura principal

```text
app/src/main/java/com/example/
├── MainActivity.kt
├── data/
│   ├── archive/       # ArchiveEngine e IsoReader (ISO 9660/Joliet)
│   ├── db/            # Room (histórico de operações)
│   └── model/         # Formatos, capacidades e estados
├── ui/
│   ├── components/    # Ícones isométricos, badges e diálogos
│   ├── screens/       # Home, CreateArchive, ArchiveInspector e Formats
│   ├── theme/         # Cores, tipografia e modos claro/escuro
│   └── viewmodel/     # ArchiveViewModel (StateFlow)
└── util/              # FormatUtils (MIME, tamanhos, compartilhamento)
```

## Privacidade

Todo o processamento acontece **100% no dispositivo**. Nenhum arquivo é enviado para servidores externos.
