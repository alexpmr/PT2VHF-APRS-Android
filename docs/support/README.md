# PT2VHF Support no Android (#110)

Tela "Apoie o projeto": contribuição voluntária por Pix, Buy Me a Coffee e GitHub Sponsors.

É uma porta do módulo publicado no **PT2VHF Mesh Analyzer v0.7.0** (repositório `alexpmr/PT2VHF-Mesh-Analyzer`, tag
`v0.7.0`). O contrato, a chave pública, a configuração assinada e o formato são os mesmos. A documentação de
referência continua lá e vale aqui: `docs/support/ARCHITECTURE.md`, `SECURITY.md`, `THREAT_MODEL.md`,
`TEST_PLAN.md`, `KEY_MANAGEMENT.md`, `INCIDENT_RESPONSE.md`, `DEPLOYMENT.md`, `support.schema.json` e
`support.example.json`. Este arquivo descreve só o que é diferente no Android.

## Regras do produto

O app continua 100% gratuito, sem publicidade, sem assinatura obrigatória, sem função restrita e sem diferença entre
quem contribui e quem não contribui. Nenhuma função do app consulta o módulo (há teste que exige isso), e uma falha
dele só faz a tela mostrar "Contribuições temporariamente indisponíveis".

## Onde está

| Responsabilidade | Mesh Analyzer (Python) | Android (Kotlin) |
|---|---|---|
| Âncoras de confiança e limites | `support/trust.py` | `support/SupportTrust.kt` |
| Erros | `support/errors.py` | `support/SupportTrust.kt` (`SupportException` e filhas) |
| Assinatura Ed25519 | `support/crypto.py` (`cryptography`) | `support/SupportCrypto.kt` (Google Tink) |
| JSON estrito e esquema | `support/schema.py` | `support/StrictJson.kt`, `support/SupportSchema.kt` |
| Endereços permitidos | `support/urls.py` | `support/SupportUrls.kt` |
| Pix (BR Code, CRC16, QR) | `support/pix.py` (ReportLab) | `support/Pix.kt` (ZXing) |
| Download HTTPS | `support/client.py` | `support/SupportClient.kt` |
| Cache e estado | `support/store.py` | `support/SupportStore.kt` |
| Orquestração | `support/service.py` | `support/SupportService.kt` |
| Interface | `ui.html` (modal, rotas `/api/support/*`) | `ui/SupportUi.kt` (Compose), botão ♥ em `ui/App.kt` e na aba Sobre de `ui/SettingsUi.kt` |
| Textos | `I18N` do `ui.html` (pt, en, es) | `res/values*/strings_v150.xml` (en, pt, es, fr, it) |

O pacote `com.pt2vhf.aprs.support` é Kotlin puro: não importa nada do Android nem do resto do app (teste exige).

## Diferenças em relação ao Mesh Analyzer

- **Ed25519:** o Android só tem Ed25519 nativo a partir da API 33 e o app atende a API 26, então a verificação usa o
  **Google Tink** (`com.google.crypto.tink:tink-android:1.24.0`, Apache-2.0, mantido pelo Google, Java puro,
  classe `subtle.Ed25519Verify`). Não há criptografia própria. Os testes de unidade assinam com o Ed25519 do JDK e
  verificam com o Tink, o que também confere as duas implementações entre si.
- **QR Code:** `com.google.zxing:core:3.5.4` (Apache-2.0, Java puro, sem rede), correção M. A matriz pode diferir da
  do ReportLab (máscara), mas o conteúdo é o mesmo; o teste lê o QR de volta e compara com o BR Code.
- **BR Code:** idêntico caractere a caractere ao `pix.py`; os vetores em
  `app/src/test/resources/support/pix_reference_vectors.tsv` foram gerados pela referência.
- **JSON estrito:** analisador próprio e pequeno (`StrictJson.kt`), porque o `org.json` do Android aceita chave
  duplicada e ponto flutuante. Pares de substitutos UTF-16 válidos (emoji) são aceitos; substitutos soltos, não.
- **HTTPS:** `HttpsURLConnection` do sistema, só autoridades do sistema (o app não confia em certificados do usuário
  nem permite texto puro), nome do servidor conferido, TLS 1.2 ou 1.3 forçado no socket, sem redirecionamento, sem
  cache, tempo limite de 8 s. Se algum código instalar um gerenciador global de cookies, o módulo não consulta.
  User-Agent `PT2VHF-APRS-Client/<versão>`; só User-Agent e Accept são enviados.
- **Arquivos:** `noBackupFilesDir/pt2vhf-support/` (fora do backup do Android): `support.json`,
  `support.json.sig` e `state.json`, com gravação atômica (arquivo temporário e `ATOMIC_MOVE`).
- **Sem rotas:** não há página remota nem acesso por outro aparelho. A tela não aparece na API para outros apps
  (`ApiReceiver`), e há teste que exige isso.
- **Navegador:** os links abrem com `ACTION_VIEW` + `CATEGORY_BROWSABLE` e um seletor que só casa com navegadores, para
  não abrir em janela interna nem em outro app que se registre para o domínio. O endereço é conferido de novo pela
  configuração validada na hora de abrir, e o nome do servidor aparece ao lado do link.
- **Copiar:** o botão copia o código guardado em memória (`PixCode.payload`), não o texto da tela.
- **Google Play:** o build da loja (`./gradlew bundleRelease -Pplay=true`) define `BuildConfig.SUPPORT_SCREEN = false`
  e não mostra o botão nem a tela. O APK do site mostra. Motivo: a política de pagamentos do Google Play só dispensa
  o faturamento do Google para gorjeta 100% ao criador e não cita Pix; a decisão final é do mantenedor.

## Testes

| Arquivo | O que cobre | Tipo |
|---|---|---|
| `SupportCryptoTest` | assinatura válida, byte alterado, outra chave, chave trocada sob key_id confiável, revogada, algoritmo diferente, `.sig` malformado ou ausente, rotação, âncoras = exatamente a chave de produção e revogadas vazia | unidade (JVM) |
| `StrictJsonTest` | BOM, UTF-8 inválido, chave duplicada, ponto flutuante, null, profundidade, tamanhos, invisíveis | unidade |
| `SupportSchemaTest`, `SupportUrlsTest` | campo desconhecido, tipos, datas, validade, Pix completo, endereços exatos e hostis | unidade |
| `PixTest` | CRC, exemplo do Banco Central, vetores da referência, chaves, valores, QR lido de volta | unidade |
| `SupportClientTest` | só os dois endereços, tamanho, redirecionamento, status, erros de rede, conexão configurada, TLS 1.2+ | unidade (rede simulada) |
| `SupportServiceTest` | rollback, replay, versão reutilizada, vencida/futura, cache revalidado e apagado quando adulterado, 24 h, relógio voltando, estado corrompido, recuo, logs sem dados sensíveis | unidade |
| `SupportWiringTest` | ninguém mais usa o módulo, nada na API externa, nenhuma chave privada no repositório, build do Play sem tela, traduções completas | unidade (lê o código) |
| `androidTest/.../SupportScreenTest` | tela num emulador: meios, Pix de R$ 25, cópia do código, aviso sempre visível, configuração adulterada e configuração publicada no site com a chave de produção | instrumentado (emulador no CI, workflow `support-ui.yml`) |

Todas as chaves dos testes são descartáveis, geradas na hora e nunca gravadas. Nenhum teste faz pagamento.

## Riscos que continuam existindo

- Aparelho recém-instalado (ou com dados apagados) aceita qualquer configuração assinada e ainda válida, mesmo antiga.
- Relógio errado no aparelho muda o resultado da conferência de validade.
- Revogação de chave só chega com versão nova do app.
- Se a atualização do app não for assinada, quem controlar o site pode distribuir um app adulterado, o que anula os
  controles deste módulo. (O APK do site é assinado; o aviso de atualização só aceita APK de www.pt2vhf.com.)
- A configuração publicada vence em 02/03/2027. Sem renovação pelo mantenedor, a tela passa a mostrar
  "Contribuições temporariamente indisponíveis".
