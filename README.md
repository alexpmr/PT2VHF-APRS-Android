# PT2VHF APRS Client for Android

Cliente APRS para Android (8.0 ou superior) do projeto PT2VHF: mapa com estações e enlaces RF,
mensagens, beacon, modo tracker com SmartBeaconing em segundo plano e TNC KISS por Bluetooth, TCP, USB-OTG
ou pelo próprio áudio do celular (modem AFSK 1200).

**Download oficial:** https://www.pt2vhf.com/android

**Google Play:** https://play.google.com/store/apps/details?id=com.pt2vhf.aprs (desde a 1.4.2). O build da loja é gerado com `./gradlew bundleRelease -Pplay=true` (sem o aviso de
atualização do site); guia, política de privacidade e ficha da loja em [docs/play](docs/play/README.md).

## Recursos da versão 1.7.1

- APRS-IS com servidor à escolha (padrão `soam.aprs2.net:14580`, lista de servidores ou "Outro…"),
  passcode calculado automaticamente a partir do indicativo e filtro editável (padrão `r/4000`).
- Reconexão automática ao trocar entre Wi-Fi e dados móveis.
- Mapa (OpenStreetMap) com estações e enlaces RF comprovados; internet e redes digitais (DMR, D-STAR…)
  não contam como RF. Tipos de mapa: Padrão, Escuro, Cinza claro, Topográfico (OpenTopoMap) e Automático.
- Mensagens: conversas, canal geral (CQ) e boletins; ACK, novas tentativas, "Desistir do ACK e reenviar" e
  notificações por tipo com som próprio (pessoais, boletins, CQ, ACK, digi e alertas).
- Botão **Enviar beacon** e **modo tracker** (SmartBeaconing) com notificação fixa.
- TNC KISS por Bluetooth (Mobilinkd, BTECH UV-Pro, Radtel RT-950 Pro, ICOM ID-5200, Anytone 890 e similares) com monitor ao vivo.
  - **Anytone 890** (firmware 1.05, relato do KF7TBM em 22 e 23/12/2026, testado com o app 1.6.1): no app, conexão
    **Bluetooth**; no rádio, **"Bluetooth TNC mode"**. O **APRS** precisa estar **ligado e decodificando** no rádio, o
    **GPS travado** (satélites fixados) e o **SSID** do indicativo tem de ser o **mesmo** no rádio e no app. Ele fez
    check-in no APRS Thursday por RF pelo app.
  - HTs sem TNC (por exemplo Retevis 3S) funcionam pelo **modem de áudio AFSK 1200** com cabo/adaptador de
    impedância e PTT por VOX ou por adaptador USB-serial. O Retevis Ailunce HA2 ainda não foi testado.
- TNC KISS por **Bluetooth LE** (serviço KISS BLE ou Nordic UART) e, no modo AFSK, **PTT por RTS/DTR ou CAT** por
  adaptador USB-serial. Rádios cujo Bluetooth é só de programação (TIDRADIO H3/H8/H9) funcionam pelo modem de
  áudio (AFSK) com cabo.
- **Escuta por RTL-SDR** (só recepção): dongle no celular por USB-OTG (app gratuito "SDR driver") ou servidor
  `rtl_tcp` na rede; frequência APRS padrão do país onde você está, pela rede celular ou pelo GPS (145,570 no Brasil), com troca manual. Com o dongle ligado, tocar no chip "TNC" do topo já começa a escutar.
- **Data da versão** ao lado do número em Sobre e na tela de abertura, entre parênteses (dia em que a versão foi gerada).
- **iGate** (RF ↔ APRS-IS) e **digipeater inteligente** no próprio celular, ligados pelo TNC (padrão desligado).
- Aviso de nova versão pelo site www.pt2vhf.com (o aviso de "Downloads no site oficial" na abertura saiu na 0.1.8).
- Na versão da Google Play, atualização automática ao abrir o app (Play In-App Updates).

## Novidades da 1.7.1

- **Colaboradores** no Sobre: lista única com o app do PC (19 indicativos que mandaram sugestões e correções).
- **Apagar seletivamente:** em Configurações → Sistema → Dados locais, marque o que apagar: estações por tipo, tracklog,
  histórico RF, mensagens, logs, objetos e rotas.

## Novidades da 1.7

- **Tracklog em trechos:** o fim de um dia não é mais ligado por uma reta ao começo do outro; o GPX sai com um
  `<trkseg>` por trecho.
- **Suas estações sempre aparecem:** o filtro do APRS-IS inclui as estações do seu indicativo, e o mapa avisa quando
  falta posição para o filtro de raio.
- **Anytone 890** na lista de rádios (Bluetooth TNC mode, APRS ligado, GPS travado, mesmo SSID).

## Novidades da 1.6.1

- **Atualização automática pela Google Play:** ao abrir, o app verifica se há versão nova na loja, baixa em segundo
  plano e pergunta "Reiniciar agora / Depois" quando termina.

## Novidades da 1.6

- **Mensagens:** o campo de filtro aceita digitação de novo (o teclado abria e fechava sozinho), e dá para apagar
  **uma conversa** (manter pressionada na lista) ou **uma mensagem** (manter pressionado o balão), com confirmação.
- **Sair** não deixa mais a notificação "APRS-IS disconnected" na barra.
- Nome curto **APRS** embaixo do ícone na tela inicial.
- **Chips de tipo com contagem** sobre o mapa (Todos, Móvel, Fixa, Clima, Digipeater, iGate…): tocar filtra o mapa e a
  aba Estações juntos (#58.1).
- **Busca no mapa** (⌕, #58.1, na 1.7.2): indicativo procurado só nas estações do aparelho; lugar pelo
  Nominatim do OpenStreetMap, só ao tocar em "Buscar lugar". Tocar no resultado centraliza o mapa.
- Build da Google Play otimizado com **R8** (app menor), com teste de fumaça em emulador no CI.

## Novidades da 1.5

- Estações **LoRa APRS** (posição comprimida) aparecem no mapa e em Estações (#109).
- Tela **Apoie o projeto** (♥), só no APK do site; o build do Google Play não tem a tela (#110).
- **TIDRADIO H3** (#113): o Bluetooth do H3 é só para programação (não tem TNC KISS nem APRS). Ao tentar
  conectar pelo BLE, o app explica isso e indica o modem de áudio (AFSK) com cabo, em vez de "sem serviço KISS".
- **Android Auto removido** (como na 1.4.2): o Google não aceita cliente APRS no painel do carro; o modo carro
  dentro do app continua.

## Novidades da 1.4

- **ACK de mensagens corrigido**: mensagens repetidas são confirmadas de novo e ACK de `INDICATIVO-7` vale para
  mensagem enviada a `INDICATIVO` (relatado pelo mantenedor e por PT2ATC; não testado em campo).
- Manter pressionada a mensagem enviada: **Desistir do ACK e reenviar** em um toque.
- Nova aba **Notificações**: cada tipo (pessoais, boletins, CQ, ACK, digi, alertas) com ligar/desligar, som próprio
  e botão Testar (sugestão de PU2PYC).
- Tracker: **Iniciar/Parar** e **Modo carro** no topo, informações no fim (sugestões de PU2MUS).
- Mapa: **◎ Você** passa a seguir a minha estação até arrastar o mapa (sugestão de PU2MUS).
- Campo do servidor sempre em minúsculo (PU2PYC) e chip do TNC com o nome completo do rádio.

## Novidades da 1.3

- **Modo iGate no celular**: pacotes ouvidos pelo TNC vão para o APRS-IS e, se ligado, mensagens da internet para
  estações ouvidas localmente voltam para o RF (sugestão de PY6TL; não testado com rádio real).
- **Digipeater inteligente**: repete WIDEn-N/fill-in com limites de canal, raio, estação e minuto, aprende os digis
  vizinhos e mostra por que deixou de repetir (não testado com rádio real).
- Tela Rádio: botão **Apagar tudo** no Monitor ao vivo, botão **Apagar estatísticas** (zera RX/TX do TNC sem
  desconectar) e a lista de **aparelhos pareados some enquanto o TNC está conectado**.
- O chip do topo mostra o **nome do rádio** (ex.: TH-D75) em verde quando conectado e volta a **TNC** vermelho
  quando desconectado.
- Modo carro e Android Auto: "Última mensagem" passa a **"Última mensagem/informação"**.
- PY6TL entra nos colaboradores (PU2PYC, PP5AU, PU2MUS, PP5PK, PY6TL).

Sugestões de PU2PYC: Apagar tudo, Apagar estatísticas, nome do rádio no topo e "Última mensagem/informação".

## Novidades da 1.2

- **Tipo de mapa, incluindo mapa escuro**: Padrão, Escuro, Cinza claro, Topográfico e Automático, no botão ◐ do
  mapa e em Configurações → Mapa. O brilho do mapa vale em qualquer tipo.
- Versão para **iPhone/iPad** em testes (pasta `ios/`, distribuição pelo TestFlight).

## Novidades da 1.1

- **TNC KISS por Bluetooth LE**: Mobilinkd TNC4, PicoAPRS, trackers LoRa APRS e outros com serviço KISS BLE ou
  Nordic UART, sem parear (não testado em TNC BLE real).
- **PTT por RTS/DTR ou CAT** no modo AFSK, por adaptador USB-serial (Digirig, FTDI, CP210x): Kenwood/Elecraft,
  Yaesu e Icom CI-V (não testado com rádio real).
- Ficha da estação mostra o **rádio/aplicativo** usado (tabela aprs-deviceid), status Mic-E, PHG decodificado,
  frequência anunciada, status e caminho do último pacote. Estações **Mic-E** (Kenwood, Yaesu…) aparecem no mapa.
- E-mails e sites no comentário da estação viram **links**.
- **Sons** ao receber confirmação (ack) de mensagem e, pelo TNC, ao ouvir meu pacote repetido por um digipeater.
- Indicativo vai para a lista do site logo após instalar/atualizar ou trocar o indicativo; PT2VHF também entra.
- PP5PK entra nos colaboradores (PU2PYC, PP5AU, PU2MUS, PP5PK).

Fonte da identificação de aparelhos: [aprs-deviceid](https://github.com/aprsorg/aprs-deviceid) (Hessu OH7LZB,
CC BY-SA 2.0).

## Novidades da 1.0

- Configurações com **Salvar sempre visível** (também no cabeçalho) no Android 15/16, tablets e navegação por 3 botões.
- SSID não volta mais sozinho para -9/-7; ao sair com alterações o app pergunta se quer salvar.
- Janela **"Qual SSID usar?"** com as recomendações de WB4APR (ⓘ ao lado do campo SSID).
- Nova aba **Sobre** com versão, site e colaboradores (PU2PYC, PP5AU, PU2MUS).
- Mensagens saem **sem acentos** por padrão (opção em Configurações → Mensagens).
- ~~Android Auto~~: removido na 1.4.2 (o Google não aceita cliente APRS em nenhuma categoria de app de carro).
- Indicativo informado na consulta de versão nova (lista de estações no site; pode desligar).
- ICOM ID-5200 na lista de rádios que funcionam.

## Novidades da 0.1.15

- Banner de abertura com a arte do APRS e www.PT2VHF.com por cerca de 2 s (toque pula).
- Configurações reorganizadas em 7 abas: Estação, APRS-IS, Beacon, Posição, Mapa, Mensagens e Sistema.
- Mensagens: botões **Minhas / Todas** (inclui mensagens entre outras estações, só leitura) e **Agrupadas / Lista**.
- Campos de busca sem cortar o texto e textos que faltavam traduzidos nos 5 idiomas.

## Novidades da 0.1.14

- Tela de Mensagens compacta e legível com o teclado aberto, Enviar em ícone e atualização na hora de mensagens novas.
- Só indicativos de radioamador válidos no mundo (tabela de prefixos da ITU), com o país do prefixo.
- Ficha da estação com abas **Trilha** e **Mensagens**; filtros por região, SSID, símbolo e visto por último.
- Nova aba **Comunidade** com rodadas de check-in (ex.: APRS Thursday), participantes e países.
- Mapa com agrupamento de estações próximas e camada de clima; decodificador de pacote e tabela de frequências APRS.
- Importação das configurações do APRSdroid.

## Novidades da 0.1.13

Primeira versão pública depois da 0.1.9 (reúne as candidatas QA 0.1.10 a 0.1.12):

- Mensagens: APRS-IS verificado tem prioridade para mensagens privadas com fallback RF, sem TX duplicado; envio
  interrompido vira "Interrompida" com Reenviar, em vez de ficar pendente para sempre; ACK/REJ e reply-ack corrigidos.
- Exclusão segura de mensagens e estações (lixeira em Estações), com o banco gravado antes da tela.
- Observações meteorológicas (WX) e validação básica do indicativo do operador.
- **Ficha da estação em tela cheia** com Visão geral (recepção nas últimas 24 h, iGates, último salto, outros SSIDs),
  **Caminho** do pacote salto a salto, **Telemetria e clima** com gráficos (T# com PARM/UNIT/EQNS/BITS) e pacotes brutos.
- **Ordenação em um toque** da lista de estações por Tipo, Nome, Distância ou Recentes; tocar de novo inverte.
- **Ícones do mapa maiores e nítidos**, com tamanho Pequeno/Médio/Grande em Configurações.

## Novidades da 0.1.9

- **Modem AFSK 1200 pelo áudio** do celular (o celular vira o TNC; PTT por VOX ou interface) e **TNC KISS por USB-OTG**
  (CDC-ACM, FTDI, CP210x).
- Aba **Logs** com todos os pacotes, filtros, detalhes e exportação TXT/CSV.
- Objetos e itens APRS criados pelo mapa; posição fixa; rotas GPX com distância restante; **modo carro**.
- Aviso de nova versão com notificação e "Ignorar esta versão"; boletim de versão só via APRS-IS.
- Widget na tela inicial, economia de bateria, backup das configurações, enviar log, reenvio de mensagens visível
  e configurável, apagar mensagens por tipo, data e tempo decorrido nas mensagens.

## Novidades da 0.1.8

- Perfis Base, Móvel, Portátil e **Somente recepção** (nenhum beacon, mensagem ou ACK sai).
- Mensagens em SQLite com retenção configurável; pressão longa para responder ou mandar mensagem direta;
  busca de indicativo para nova conversa; filtros combináveis; acentos UTF-8/CP1252 exibidos corretamente.
- Mapa: brilho ajustável, indicativo ao lado do símbolo, meus enlaces RF, cobertura RF do meu TNC e trilha
  da estação seguida.
- Rádio: KISS por TCP (Direwolf etc.), meus enlaces RF, alcance e recordes RF, diagnóstico exportável.
- Tracklog com cor, espessura, opacidade, retenção e exportação GPX.
- Beacon com ambiguidade de posição, frequência de voz, altitude e corner pegging editável; seletor visual
  de símbolo; alertas de estações favoritas; API opcional para outros apps ([API.md](API.md)).

## Apoie o projeto (1.5, #110)

O app é e continuará 100% gratuito, sem publicidade e sem funções restritas. No APK do site, o botão **♥** (topo e
aba Sobre) abre a tela de contribuição voluntária por Pix, Buy Me a Coffee e GitHub Sponsors. Os meios vêm de uma
configuração assinada publicada em www.pt2vhf.com e só são consultados quando a tela é aberta. O build do Google
Play não tem a tela. Detalhes de segurança em [`docs/support/README.md`](docs/support/README.md).

## Desenvolvimento

```bash
./gradlew testDebugUnitTest assembleDebug
```

O APK de release é assinado no GitHub Actions com os segredos `ANDROID_KEYSTORE_BASE64`,
`ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` e `ANDROID_KEY_PASSWORD`. Commits na `main` cujo título
começa com `release:` geram o APK assinado.

## Publicação de novas versões e site oficial

Toda nova versão do Android deve ser acompanhada da atualização do repositório
[`PT2VHF-Site`](https://github.com/alexpmr/PT2VHF-Site): APK assinado em
`downloads/aprs-android/`, metadados do produto `aprs-android` em `updates.json`,
página `/android`, changelog, recursos/requisitos relevantes, tabela de downloads
e endpoint OTA `update.php?product=aprs-android`.

O identificador de contador de downloads do APK é `android-apk` e **não muda**
com a versão: os downloads manuais e OTA compõem uma contagem acumulada,
sem duplicação. Verifique o arquivo público e a implantação Hostinger antes de
considerar a publicação concluída. Uma release no GitHub isoladamente **não**
constitui uma publicação completa no site.

## Internacionalização (preparada para a próxima versão)

O aplicativo utiliza recursos nativos do Android para os idiomas **português,
inglês, espanhol, francês e italiano**. Na inicialização, o idioma é escolhido
automaticamente pelas preferências de idioma do dispositivo. Idiomas não
suportados usam **inglês**, definido em `res/values/strings.xml`, como padrão.

As traduções estão em `res/values-pt/`, `values-es/`, `values-fr/` e
`values-it/`. Em Android 13 ou superior, os idiomas são anunciados ao sistema
por `res/xml/locales_config.xml`, permitindo também a seleção no menu de
idioma por aplicativo do próprio Android. O conteúdo dos pacotes APRS,
indicativos, endereços de servidores e constantes do protocolo não é traduzido.

**Atenção:** este suporte faz parte das alterações em desenvolvimento.
O APK **v0.1.0** já publicado continua com a interface original até que uma
nova release seja solicitada, compilada e publicada também no site oficial.
