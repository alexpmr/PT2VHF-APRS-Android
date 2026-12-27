# Changelog

## 1.8.4 — Google Play (27/12/2026)

Versão 1.8.4 (versionCode 33), pedida pelo mantenedor ("Gere outra versão e suba para o play com o backlog
atendido", 27/12/2026). Sai por cima da 1.8.3, que estava em revisão.

- **Chip "TNC" mostra os dispositivos e o RTL-SDR conecta sozinho (#119, refinamento do mantenedor em 27/12/2026:
  "ao clicar em tnc, irá mostrar dispositivos tnc inclusive o sdr. se um sdr for plugado por otg, conecte
  automaticamente, como em outro tnc"):** tocar em "TNC" (desconectado) abre "Conectar TNC" com os dispositivos
  encontrados: o dongle RTL-SDR em primeiro e em destaque, os adaptadores USB ligados e os rádios Bluetooth
  pareados; tocar num deles conecta. Embaixo ficam os tipos de TNC (levam à tela Rádio). Com o app aberto e nenhum TNC
  conectado, ligar um dongle RTL-SDR no USB-OTG abre o "SDR driver" e começa a escutar sozinho; ao abrir o app com o
  RTL-SDR escolhido e o dongle já ligado, a escuta também começa sozinha. **Não testado com dongle real.**

## 1.8.3 — Google Play (27/12/2026)

Versão 1.8.3 (versionCode 32), pedida pelo mantenedor ("merge tudo e suba", 27/12/2026). Sai por cima da 1.8.2, que
estava em revisão. É a primeira vez desde a 1.4 que a `main` recebe todas as versões da Google Play (1.4.2 a 1.8.3).

- **Chip "TNC" do topo abre as opções e conecta o RTL-SDR direto (#119, pedido do mantenedor em 27/12/2026):** com o
  TNC desconectado e um dongle RTL-SDR (RTL2832U) no USB-OTG, tocar em "TNC" já abre o "SDR driver" e começa a
  escutar. Sem dongle, abre "Conectar TNC" com o RTL-SDR em primeiro e em destaque, depois Bluetooth, BLE, KISS TCP,
  Áudio e USB (levam à tela Rádio) e "Reconectar o TNC atual". Conectado, o toque continua pausando. 5 idiomas.
  **Não testado com dongle real.**

## 1.8.2 — Google Play (26/12/2026)

Versão 1.8.2 (versionCode 31), pedida pelo mantenedor ("gere nova versão e suba no play", 26/12/2026). Sai por
cima da 1.8.1, que estava em revisão, e leva junto a data da versão (#117), o RTL-SDR (#116) e a busca por lugar
(#58.1).

- **Versão com a data na tela de abertura (#118, pedido do mantenedor em 26/12/2026):** o banner de abertura mostra,
  embaixo, a versão com a data entre parênteses e em fonte menor, por exemplo "Versão 1.8.2 (26/12/2026)", no mesmo
  formato do Sobre.

## 1.8.1 — Google Play (25/12/2026)

Versão 1.8.1 (versionCode 30), pedida pelo mantenedor ("gera nova versão android", 25/12/2026). Sai por cima da
1.8, que estava em revisão, e leva junto o RTL-SDR (#116) e a busca por lugar (#58.1).

- **Data da versão ao lado do número (#117, pedido do mantenedor em 25/12/2026):** em Sobre e em "Versão
  instalada" aparece, entre parênteses e em fonte menor, o dia em que a versão foi gerada (horário de Brasília), no
  formato curto do idioma, por exemplo "Versão 1.8.1 (25/12/2026)". No iOS, em Ajustes → Sobre.

## 1.8 — Google Play (25/12/2026)

Versão 1.8 (versionCode 29), pedida pelo mantenedor ("siga para play", 25/12/2026). Sai por cima da 1.7.2, que
estava em revisão, e leva junto a busca por lugar (#58.1).

- **Escuta APRS com RTL-SDR (#116, pedido do mantenedor em 25/12/2026):** novo tipo de TNC "RTL-SDR" na tela
  Rádio, só recepção. O celular recebe as amostras I/Q de 8 bits e faz sozinho a demodulação FM e AFSK 1200 (filtros
  e decimação 960 k → 192 k → 48 k, discriminador de fase, depois o mesmo modem AFSK do #44). Duas fontes: dongle no
  próprio celular por USB-OTG, aberto pelo app gratuito "SDR driver" (`marto.rtl_tcp_andro`, intent `iqsrc://`), ou
  servidor `rtl_tcp` na rede (Raspberry Pi perto da antena, por exemplo). **Frequência automática pelo país onde o
  usuário está, nunca pelo indicativo** (decisão do mantenedor): primeiro a rede celular em uso (acompanha o
  roaming), depois o país da posição do GPS, calculado no próprio aparelho pela latitude/longitude (nada sai do celular): 145,570 Brasil; 144,390 Américas do
  Norte/Central e boa parte da Ásia; 144,930 Argentina/Uruguai; 144,800 Europa/África/Rússia; 145,175 Austrália;
  144,575 Nova Zelândia; 144,660 Japão; 144,640 China/Taiwan/Hong Kong; 145,525 Tailândia. Ressintoniza sozinho ao
  mudar de país. O usuário pode fixar qualquer frequência (chips ou campo livre), além de ganho e correção em ppm.
  Pacotes entram no mapa, log e iGate RF→Internet; beacons e mensagens seguem pela Internet. 5 idiomas.
  **Não testado com dongle real** (só testes de unidade com I/Q sintético, ruído, erro de cristal e canal vizinho).

## 1.7.2 — Google Play (25/12/2026)

Versão 1.7.2 (versionCode 28), pedida pelo mantenedor ("então envie!", 25/12/2026). Sai por cima da 1.7.1.

- **Busca por indicativo ou lugar no mapa (#58.1, decisão do mantenedor em 24/12/2026):** botão ⌕ no topo do mapa
  abre um painel com um campo só. O indicativo é procurado nas estações já guardadas no aparelho (prefixo, sem
  diferença de maiúsculas; nada sai do celular). "Buscar lugar" envia só o texto digitado ao Nominatim do
  OpenStreetMap (até 5 resultados, no idioma do aparelho, no máximo 1 pedido por segundo, sem busca automática ao
  digitar). Tocar num resultado centraliza o mapa e para de seguir estação. Política de privacidade e respostas da
  Segurança dos dados atualizadas em `docs/play/`. 5 idiomas. **Não testado em aparelho.**

## 1.7.1 — Google Play (24/12/2026)

Versão 1.7.1 (versionCode 27), pedida pelo mantenedor ("versão android, compile e suba no play, atualize no site").
Sai depois da 1.7, que a Google aprovou e publicou em 24/12/2026. Enviada à revisão da Play em 24/12/2026 (produção + Alpha; AAB sha256 30f47133…c65f).

- **Colaboradores no Sobre (pedido do mantenedor, 24/12/2026):** lista única com o app do PC: PP5AU, PY4EI, PU2MUS, PP5PK,
  PT2YW, PT2PAG, PY2FDG, HA7VDI, EA3HRE, KD4E, PU2PYC, PY6TL, PY4XV, PT2ATC, PY2ARS, OE5REO, KF7TBM, PY2TED e PY2ZOT
  (Android e iOS).
- **Anytone 890 (KF7TBM):** README com as condições confirmadas: app em Bluetooth, rádio em "Bluetooth TNC mode",
  APRS ligado e decodificando, GPS travado e mesmo SSID.

- **Apagar seletivamente (#115, pedido do mantenedor em 24/12/2026):** em Configurações → Sistema → Dados locais, o
  botão **Apagar seletivamente…** abre uma lista para marcar o que apagar: estações por tipo (Móvel, Fixa, Clima,
  Digipeater, iGate…, com contagem; leva junto os enlaces RF e trilhas delas), tracklog, histórico de alcance RF,
  mensagens (cancelando as que aguardam ACK), logs de pacotes, meus objetos/itens e rotas GPX. Configurações,
  favoritos e indicativo ficam. Os objetos saem só do aparelho, sem "kill" na rede. 5 idiomas. **Não testado em
  aparelho.**

## 1.7 — Google Play (24/12/2026)

Versão 1.7 (versionCode 26), pedida pelo mantenedor ("implemente tudo pendente no backlog" / "implemente, gere o aab
e atualize o site").

- **Tracklog em trechos separados (#114):** o tracklog da minha estação deixa de ligar com uma reta o fim de um dia ao
  começo do outro. Um trecho novo começa depois de mais de 30 minutos sem pontos ou quando o ponto seguinte está longe
  demais para o tempo passado (mais de 1 km a mais de 300 km/h). Cada trecho é desenhado como linha própria e a
  exportação GPX sai com um `<trkseg>` por trecho. Retenção, cor e estilo continuam iguais.
- **Estações do próprio indicativo sempre chegam (relato do PY2TED):** o filtro do APRS-IS passa a incluir
  `b/INDICATIVO/INDICATIVO-*`, então as suas repetidoras, iGates e estação fixa aparecem mesmo quando o celular ainda
  não tem posição. Sem posição, o mapa mostra um aviso de que o filtro de raio (`r/`) não vale, com a orientação de
  ligar o GPS ou definir a posição fixa (5 idiomas).
- **Anytone 890 na lista de rádios compatíveis (relato do KF7TBM):** firmware 1.05 em modo TNC, com GPS travado e o
  mesmo SSID no rádio e no app. README ganhou também a nota sobre HTs sem TNC pelo modem AFSK.

## 1.6.1 — Google Play (22/12/2026)

Versão 1.6.1 (versionCode 25), pedida pelo mantenedor ("gere nova versão"). Substitui a 1.6 na revisão da Play.
Traz tudo da 1.6 mais:

- **Aviso de versão nova da Google Play ao abrir (pedido do mantenedor, 22/12/2026):** no build da Play, a cada
  abertura o app consulta a loja (Play In-App Updates). Se houver versão nova, a Play mostra o aviso de atualizar;
  o download corre em segundo plano e, ao terminar, o app pergunta "Reiniciar agora / Depois". O APK do site
  continua com o aviso próprio (#39). Só funciona com o app instalado pela Play; **não testado em aparelho**.

## 1.6 — Google Play (22/12/2026)

Versão 1.6 (versionCode 24), pedida pelo mantenedor ("Implemente tudo pendente da versão android e suba o aab").
Distribuição só pela Google Play (AAB assinado gerado pelo CI). Instala por cima da 1.5/1.4.x sem perder dados.

- **Mensagens: filtro aceita digitação (relato de OE5REO):** a linha do filtro sumia quando o teclado abria; o campo
  saía da tela, perdia o foco e o teclado fechava em menos de um segundo, nas quatro abas. A linha agora fica sempre
  visível.
- **Mensagens: apagar uma conversa ou uma mensagem (OE5REO):** manter pressionada uma conversa na lista (ou uma linha
  no modo Lista) oferece **Apagar conversa**; no balão, o menu ganha **Apagar esta mensagem** (conversas, CQ e
  boletins). Sempre com confirmação; mensagem ainda aguardando ACK para as tentativas antes de sumir. A lixeira de
  "apagar tudo" continua.
- **Sair sem notificação sobrando (OE5REO):** ao sair, o "APRS-IS disconnected" gerado pela própria desconexão
  republicava a notificação de estado depois que o serviço já tinha parado. O serviço agora não publica mais nada a
  partir do encerramento e remove a própria notificação.
- **Nome curto embaixo do ícone:** a tela inicial mostra **APRS**; o nome completo PT2VHF APRS Client continua na loja,
  nas configurações do Android e nas notificações.
- **Mapa: chips de tipo com contagem (#58.1):** sobre o mapa, "Todos N" e um chip por tipo presente (Móvel, Fixa, Clima,
  Digipeater, iGate…), com rolagem para o lado. Tocar filtra o mapa e usa o mesmo filtro de tipo da aba Estações
  (mapa e lista juntos); tocar de novo volta a Todos. A estação seguida continua no mapa com qualquer filtro.
  A busca por lugar (geocodificação) do #58.1 ficou para depois.
- **R8 no build da Google Play:** código e recursos encolhidos e otimizados (regras em `app/proguard-rules.pro` para
  osmdroid, Tink e ZXing; o AAB leva o mapping para os relatórios de falha). O APK do site continua sem R8. Novo job
  "R8 smoke test" no CI instala esse build num emulador, abre o app e passa o monkey pelas telas.
- **Não testado em aparelho físico.** Os três relatos do OE5REO precisam de confirmação dele.

## 1.5 — Google Play (enviada à revisão em 19/12/2026)

Versão 1.5 (versionCode 23), pedida pelo mantenedor ("implemente estes 3 itens e gere nova versão"). Distribuição só
pela Google Play (AAB assinado gerado pelo CI); **ainda não enviada à Play Console**, porque a 1.4.2 está em revisão
no Google. Instala por cima da 1.4/1.4.1/1.4.2 (mesma assinatura) sem perder dados.

- **TIDRADIO H3 por BLE (#113):** o Bluetooth do H3 (e da linha TD-H8/H9) é só para programação pelo app do
  fabricante: o rádio não tem TNC KISS nem APRS. Ao tentar conectar um desses pelo BLE, o app agora diz isso e
  indica o modem de áudio (AFSK) com cabo, em vez de "Aparelho sem serviço KISS BLE". O reconhecimento é pelo nome
  anunciado (TD-H3, H3, H3 Plus, TIDRADIO…). **Não testado com o rádio real**; se um H3 anunciar outro nome ou um
  serviço KISS, basta incluir no `BleKiss`.
- **Android Auto removido** (como na 1.4.2, ver abaixo): o app não aparece mais no painel do carro; o modo carro dentro
  do app continua.
- **Estações LoRa APRS no mapa (#109, relato de PY4XV):** posições comprimidas (Base91, comuns em trackers e iGates
  LoRa) passam a ser decodificadas; essas estações deixam de aparecer só no Log e vão para o mapa e Estações, com
  rumo/velocidade ou altitude quando vierem no pacote. **Não testado com estação LoRa real.**
- **Apoie o projeto (#110, PT2VHF Support):** botão **♥** no topo e na aba Sobre abre a tela de contribuição
  voluntária por Pix (QR Code e Pix Copia e Cola gerados no aparelho), Buy Me a Coffee e GitHub Sponsors. Só aparecem
  os meios de uma configuração assinada (Ed25519) publicada em www.pt2vhf.com; qualquer falha mostra
  "Contribuições temporariamente indisponíveis" e o resto do app segue igual. O app continua 100% gratuito, sem
  publicidade e sem diferença entre quem contribui e quem não contribui. **Escondida no build do Google Play**
  (decisão do mantenedor em 14/12/2026); fica no código para o APK do site. Mesmo contrato do PT2VHF Mesh Analyzer v0.7.0 (`docs/support/README.md`). **Não testado em
  aparelho físico; a leitura do QR Code no app do banco fica com o mantenedor.**
- **Preparação para a Google Play (já usada nos builds 1.4, 1.4.1 e 1.4.2 da Play):** nome do app passa a ser **PT2VHF APRS
  Client** em todos os idiomas (Android e iOS).
- `targetSdk`/`compileSdk` 36 (Android 16), exigência da Google Play; Android Gradle Plugin 8.9.1.
- Build da Google Play (`./gradlew bundleRelease -Pplay=true`): sem aviso de nova versão do site, porque a Play
  proíbe atualização fora da loja. O APK do site continua igual. O CI gera o `.aab` assinado (artefato
  `google-play-aab`). Guia, política de privacidade e ficha da loja em `docs/play/`.

## 1.4.2 — Google Play (18/12/2026)

Versão 1.4.2 (versionCode 22), para reenviar à Google Play.

- **Android Auto removido:** o Google recusou a 1.4.1 porque o app se declarava no Android Auto na categoria de
  pontos de interesse (estacionamento/recarga), e um cliente APRS não se encaixa em nenhuma categoria permitida.
  O app deixa de aparecer no painel do carro. O **modo carro** dentro do próprio app continua igual.

## 1.4.1 — Google Play (12/12/2026)

Versão 1.4.1 (versionCode 21), autorizada pelo mantenedor para reenviar à Google Play.

- **Android Auto não fecha mais ao abrir:** a tela do carro tinha dois botões com texto na barra de ações, e o
  modelo de lista do Android Auto aceita só um; o app fechava ao abrir no carro e o Google recusou a produção da 1.4
  ("Auto App Quality: App crashes"). "Última mensagem" agora é uma linha clicável no topo da lista.
- **Colaboradores:** PY4XV entra como apoiador na aba Sobre (Android e iOS); no iOS PY6TL também passa a aparecer.

## 1.4 — Publicada (18/11/2026; teste em aparelho pendente)

Versão 1.4 (versionCode 20), autorizada pelo mantenedor ("Gere novo apk e suba no site"). Instala por cima da 1.3
sem perder dados e é oferecida pelo aviso de atualização (OTA).

- **ACK de mensagens corrigido (#101, relatado pelo mantenedor e por PT2ATC):** toda cópia repetida de uma
  mensagem recebida volta a ser confirmada (antes só a primeira recebia ACK; se ele se perdia, o remetente ficava
  reenviando até desistir). ACK vindo de `PT2ATC-7` agora confirma mensagem enviada para `PT2ATC` (e o contrário),
  e mensagem endereçada ao indicativo sem SSID é confirmada com esse mesmo endereço. ACK com espaço no fim ou `}`
  sem número também é reconhecido, e um ACK muito rápido não é mais sobrescrito por "Aguardando". O mesmo número de
  mensagem só conta como repetição dentro de 1 hora. **Não testado em campo (RF ↔ APRS-IS).**
- **Desistir do ACK e reenviar (#105):** manter pressionada a mensagem enviada mostra "Desistir do ACK e reenviar"
  (um toque: para as tentativas e manda de novo como mensagem nova, com novo número e novo ciclo de ACK) e
  "Desistir do ACK". Em mensagem já entregue aparece "Reenviar como nova mensagem". Reenviar não cria mais duas
  sequências de tentativas em paralelo.
- **Notificações por tipo (#106, PU2PYC):** nova aba **Notificações** nas Configurações. Mensagens pessoais,
  boletins (BLN), mensagens gerais (CQ), ACK, eco do digi e alertas de favoritas têm cada um o seu canal, com
  ligar/desligar, **som próprio** (padrão, silencioso ou qualquer som do aparelho), botão **Testar** e atalho para
  vibração/prioridade no Android. Boletins e CQ começam desligados; boletim repetido em 24 h não avisa de novo.
- **Tracker (#102 e #103, PU2MUS):** **Iniciar/Parar tracker** e **Modo carro** lado a lado no topo, sem rolar; a
  parte informativa (configuração, aviso e posição manual) vai para o fim da tela.
- **Mapa: "Você" segue a minha estação (#104, PU2MUS):** tocar **◎ Você** recentra a cada nova posição até arrastar
  o mapa ou seguir outra estação; o botão fica destacado enquanto segue.
- **Servidor em minúsculo (#107, PU2PYC):** os campos de servidor (APRS-IS e TNC TCP) não ligam maiúscula nem
  corretor e guardam o endereço em minúsculo.
- **Chip do TNC com nome completo (#108):** o chip do topo mostra o nome inteiro do rádio, do tamanho exato do
  texto; se não couber, a linha de chips rola para o lado.

## 1.3 — Publicada (17/11/2026; teste em aparelho pendente)

Versão 1.3 (versionCode 19), autorizada pelo mantenedor ("Gere nova versão android e atualize o site, executando os
itens do backlog"). Instala por cima da 1.2 sem perder dados e é oferecida pelo aviso de atualização (OTA).

- **Modo iGate no celular (#95, sugestão de PY6TL):** Configurações → aba iGate/Digi (padrão desligado). Pacotes
  ouvidos pelo TNC vão para o APRS-IS com `qAR` (nunca TCPIP, TCPXX, NOGATE, RFONLY, consultas ou terceiros);
  opcionalmente, mensagens da internet para estações ouvidas localmente voltam para o RF como terceiros, com
  dedupe e limite por minuto. Exige indicativo com passcode verificado. **Não testado com rádio real.**
- **Digipeater inteligente (#52):** fill-in, WIDEn-N com trap, aliases e trace; aprende os digis vizinhos, se adapta
  à carga do canal, respeita raio, limite por estação e por minuto e dá prioridade a mensagens, ACK e emergência.
  A tela Rádio mostra contadores e o motivo de cada pacote não repetido. **Não testado com rádio real.**
- **Monitor ao vivo: botão "Apagar tudo" (#97, PU2PYC):** na linha dos filtros RX/TX/RF; limpa só o monitor da
  tela, a aba Logs mantém o histórico.
- **TNC conectado (#98, PU2PYC):** a lista "Aparelhos pareados" some enquanto o TNC está conectado e volta ao
  desconectar; o chip do topo mostra o nome do aparelho (ex.: TH-D75) em verde e volta a "TNC" vermelho quando
  desconectado (nome longo é cortado com reticências).
- **Apagar estatísticas (#99, PU2PYC):** botão no cartão "TNC conectado" que zera os contadores RX/TX sem
  desconectar e sem apagar pacotes, estações ou mensagens.
- **"Última mensagem/informação" (#100, PU2PYC):** novo título do cartão no modo carro e no Android Auto, porque
  ele também mostra boletins e informações. Traduzido em EN/ES/FR/IT.
- **Colaboradores (#96):** PY6TL entra na aba Sobre (PU2PYC, PP5AU, PU2MUS, PP5PK, PY6TL).

## 1.2 — Publicada (17/11/2026; teste em aparelho pendente)

Versão 1.2 (versionCode 18), autorizada pelo mantenedor ("Lance a versão 1.2 no site"). Instala por cima da 1.1
sem perder dados e é oferecida pelo aviso de atualização (OTA).

- **Tipo de mapa, incluindo mapa escuro (#94):** botão ◐ no mapa e Configurações → Mapa → "Tipo de mapa":
  **Padrão** (OpenStreetMap), **Escuro** (bom à noite e no carro), **Cinza claro**, **Topográfico** (OpenTopoMap)
  e **Automático** (escuro quando o sistema estiver no modo escuro). Troca na hora, sem perder posição e zoom, e a
  escolha fica salva. Escuro e Cinza são filtros de cor só nos tiles, então ícones, indicativos e trilhas não mudam;
  o brilho do mapa (#22) continua valendo em qualquer tipo e o minimapa da ficha usa o mesmo tipo. A atribuição de
  cada fonte aparece no canto do mapa. Satélite não foi incluído: os servidores gratuitos proíbem uso em app ou
  exigem chave paga.
- **Versão iOS em testes:** o repositório passa a ter o app nativo para iPhone/iPad (pasta `ios/`), que será
  distribuído pelo TestFlight. Não muda nada no Android.

## 1.1 — Publicada (13/11/2026; testes item a item pendentes)

Versão 1.1 (versionCode 17), autorizada pelo mantenedor ("Gere nova versão completa com todo o backlog
implementado"). Instala por cima da 1.0 sem perder dados e é oferecida pelo aviso de atualização (OTA).

- **Rádio/aplicativo da estação e mais dados do pacote (#89):** a ficha da estação mostra o aparelho ou programa
  (pelo destino/tocall ou pelos caracteres de fabricante do Mic-E, tabela pública
  [aprs-deviceid](https://github.com/aprsorg/aprs-deviceid), Hessu OH7LZB, CC BY-SA 2.0), "Desconhecido (APxxxx)"
  quando não está na tabela, status Mic-E (Em rota, Em serviço, Emergência…), PHG decodificado (W, m, dB, direção),
  frequência/tom/offset anunciados no comentário, último status (`>`) e o caminho do último pacote. **Mic-E agora
  é decodificado por completo** (posição, velocidade, rumo, altitude): estações Kenwood/Yaesu em Mic-E passam a
  aparecer no mapa, na lista e no decodificador de pacotes.
- **E-mail e site no comentário viram link (#88):** na ficha da estação, `nome@dominio` abre o aplicativo de e-mail
  com o destinatário e `www.`/`http(s)://` abre o navegador; sem aplicativo, aparece um aviso.
- **Sons de ack e de eco do digi (#90):** em Configurações → Mensagens, "Som ao receber confirmação (ack)" (ligado)
  e "Som quando um digipeater repete meu pacote" (desligado). Toca uma vez por mensagem/pacote, pelo canal de
  notificação próprio (troca o som nas configurações do Android, respeita silencioso/Não perturbe e funciona com a
  tela apagada). O eco só existe pelo TNC (RF), não pelo APRS-IS.
- **Lista de estações do site (#86):** o app informa o indicativo logo após instalar/atualizar e logo após salvar
  um indicativo novo, sem esperar 1 h/12 h; **PT2VHF** deixou de ser tratado como indicativo de exemplo.
- **Colaboradores (#87):** PP5PK entra na aba Sobre (PU2PYC, PP5AU, PU2MUS, PP5PK).
- **TNC KISS por Bluetooth LE (#92):** nova opção "Bluetooth LE" na tela Rádio, com busca de aparelhos próximos
  (sem parear). Aceita o serviço KISS BLE padrão (Mobilinkd TNC4, PicoAPRS, trackers LoRa APRS e outros) e o
  Nordic UART; quadros maiores que o MTU vão em pedaços; reconecta sozinho. **Não testado em TNC BLE real.**
- **PTT por RTS/DTR ou CAT no modo AFSK (#93):** em Rádio → AFSK, novo cartão "PTT do rádio" com VOX (padrão, como
  antes), RTS, DTR ou CAT por um adaptador USB-serial na porta OTG (Digirig, cabo FTDI/CP210x ou a USB do rádio).
  CAT: Kenwood/Elecraft (`TX;`/`RX;`), Yaesu FT-991/891/DX (`TX1;`/`TX0;`), Yaesu FT-817/857/897 (5 bytes) e
  Icom CI-V (`1C 00`, endereço configurável). O PTT é solto sempre, mesmo em erro; sem o adaptador, o pacote não
  sai. A porta do PTT abre com DTR/RTS desligados. **Não testado com rádio real.**

## 1.0 — Publicada (13/11/2026; testes item a item pendentes)

Primeira versão 1.0 (versionCode 16), autorizada pelo mantenedor ("Implemente todos e suba no site"). Instala por
cima da 0.1.15 sem perder dados e é oferecida pelo aviso de atualização (OTA): o app já compara 1.0 > 0.1.15.

- **Botão Salvar sumido no Android 16 (#85):** a tela de Configurações agora respeita as barras do sistema e o
  teclado (modo borda a borda obrigatório no Android 15/16), então "Cancelar" e "Salvar" ficam acima da barra de
  navegação/tarefas em celular e tablet. O **✓ Salvar** também aparece no cabeçalho. A ficha da estação recebeu a
  mesma correção.
- **SSID que "voltava" para -9/-7 (#80):** tocar no perfil já marcado não recarrega mais nada; trocar de perfil nas
  Configurações mantém o SSID que você digitou; abaixo do campo aparece "Salvo no perfil …". **Voltar/Cancelar não
  descarta mais em silêncio:** com alterações pendentes o app pergunta "Salvar / Descartar". A troca rápida de
  perfil no Rastreador mostra o indicativo que vai entrar (ex.: PY2ARS-9 → PY2ARS-7).
- **"Qual SSID usar?" (#82):** janela com as 16 recomendações de SSID de WB4APR, destacando a sugestão do perfil e
  mostrando o indicativo completo. Abre sozinha na primeira edição do SSID (até marcar "Não abrir sozinha de novo")
  e sempre pelo ⓘ do campo; tocar numa linha preenche o SSID. É só orientação, nada é transmitido.
- **Aba Sobre (#79):** 8ª aba das Configurações com nome e versão do app, verificação de atualização, Enviar log,
  link para pt2vhf.com/aprs-android e os colaboradores **PU2PYC, PP5AU e PU2MUS**. A seção Sobre saiu do fim de Sistema.
- **Mensagens sem acentos (#77):** nova opção em Configurações → Mensagens, **ligada por padrão**: "Olá, tudo bem?
  Câmbio!" sai como "Ola, tudo bem? Cambio!", antes de contar os 67 caracteres; símbolos como º/ª, aspas e travessão
  viram equivalentes ASCII e emojis viram "?". Vale para conversas, respostas, boletins, check-ins e o boletim de
  versão; o balão mostra o texto como saiu. Mensagens recebidas não mudam.
- **Registro do indicativo na consulta de versão (#84):** a consulta de versão nova leva só o indicativo (sem SSID,
  posição ou locator) para a lista de estações do site; caixa em Configurações → Sistema para desligar.
- **ICOM ID-5200 (#78)** na lista de rádios que funcionam (TNC KISS por Bluetooth).
- **Android Auto (#68, primeira versão):** no painel do carro, lista das estações mais próximas com distância,
  estado APRS-IS/TNC/GPS, **Beacon agora** e **Última mensagem**. Usa só modelos da biblioteca Car App. Fora da Play
  Store o Android Auto exige o modo desenvolvedor com "Fontes desconhecidas"; **ainda não testado em carro/DHU**.
- Continuam dependendo de teste em aparelho, servidor e rádio reais (sem mudança de código nesta versão): P0 #60
  (envio que fica tentando) e #62 (fechamento ao apagar), #25, #37 e #54.
- Testes de unidade novos: remoção de acentos, tabela de SSID, comparação 1.0 > 0.1.15 e montagem da URL do #84.

## 0.1.15 — Publicada (10/11/2026, beta; testes item a item pendentes)

- **Banner de abertura (#75):** a arte "APRS · www.PT2VHF.com" aparece em tela cheia por cerca de 2 s ao abrir o app
  (só na abertura a frio; girar a tela, voltar do segundo plano ou abrir pela notificação não repete). Tocar pula.
  A imagem aparece inteira sobre o mesmo azul das bordas, inclusive na splash do sistema; conexão, rastreador e
  permissões continuam carregando por trás.
- **Configurações em 7 abas (#74):** Estação, APRS-IS, Beacon, Posição, Mapa, Mensagens e Sistema, em tela cheia com
  Salvar fixo embaixo. Nenhuma opção mudou de efeito, só de lugar; trocar de aba não perde o que foi digitado e um
  erro de validação abre a aba do campo. Na primeira configuração abre em Estação com o aviso do indicativo
  obrigatório; a última aba aberta é lembrada durante a sessão.
- **Mensagens: "Minhas / Todas" e "Agrupadas / Lista" (#73):** em Conversas, "Todas" mostra também as mensagens
  trocadas entre outras estações (só leitura: sem ACK, notificação ou resposta, com origem → destino); "Lista" mostra
  uma mensagem por linha em ordem cronológica. As duas escolhas ficam salvas. As mensagens de terceiros passam a ser
  guardadas (com a mesma retenção) para o histórico aparecer ao trocar para "Todas".
- **Busca sem cortar o texto (#72):** os campos de busca de Estações, Logs e Mensagens mostram o texto inteiro,
  inclusive com fonte grande.
- **Traduções (#76):** o erro "sem resposta do serviço de envio", o erro de escrita no APRS-IS e o formato de data
  dos filtros agora seguem o idioma do app. Tipos de estação, situação das mensagens e erros de conexão vêm de
  constantes únicas, com teste garantindo que todos têm tradução (dados gravados antes continuam reconhecidos).
- Fica para depois: **Android Auto (#68)** (biblioteca Car App, aprovação do Google e teste em carro/DHU). Os P0
  #60/#62 e os itens #25/#37/#54 continuam dependendo de teste em aparelho, servidor e rádio reais.
- Testes de unidade novos: mensagens de terceiros, agrupamento/lista e cobertura das traduções dos valores internos.

## 0.1.14 — Publicada (10/11/2026, beta; testes item a item pendentes)

- **Mensagens mais compactas e legíveis (#56, #65, #28):**
  - Causa do #56 encontrada: a janela do app não repassava a altura do teclado à tela, então o cabeçalho e a barra
    inferior continuavam visíveis e o campo de escrever virava uma faixa fina. Agora, com o teclado aberto, cabeçalho
    e barra inferior somem, o campo tem sempre uma linha inteira e cresce até 5 linhas; o histórico é que encolhe.
  - Cabeçalho em duas linhas baixas: só o **indicativo** (sem "PT2VHF APRS Client for Android"), selo "Somente
    recepção" quando for o caso, Enviar beacon, Configurações e chips APRS-IS/TNC/GPS menores.
  - Conversa: **Voltar em ícone (←)** na mesma linha do contato; **Enviar virou ícone** de avião de papel com área de
    toque de 48 dp e indicador de progresso; a linha "Para:" só aparece nos chats Geral e Boletins.
- **#64 Mensagens atualizam sozinhas:** a lista de conversas volta ao topo quando chega mensagem nova (ou mostra
  "↑ Nova mensagem" se você rolou para baixo); conversa, Geral e Boletins rolam para a nova se você estava no fim,
  senão aparece "↓ Nova mensagem".
- **#59 Só indicativos válidos no mundo:** tabela de blocos de prefixos da ITU embarcada (sem internet). Recusa
  palavras e prefixos inexistentes com o motivo; mostra o país do prefixo enquanto você digita; avisa quando o
  indicativo salvo ou o do backup é inválido (o app não conecta nem transmite). Destinos de mensagem (CQ, BLN,
  objetos, serviços) continuam livres, só com aviso. Prefixo válido não comprova licença.
- **Ficha da estação (#58.4):** novas abas **Trilha** (1 h · 6 h · 1 dia · 3 dias · 7 dias, mapa, pontos e
  distância total) e **Mensagens** (conversa com a estação e campo para responder); bandeira e país pelo prefixo.
- **Filtros das estações (#58.3):** busca por indicativo ou comentário, região (país pelo prefixo), só com posição
  conhecida, SSID 0–15, símbolo, visto por último (1 min a 30 dias) e contador de filtros ativos no botão.
- **Comunidade (#58.5):** nova aba em Mensagens com rodadas de check-in (APRS Thursday já cadastrada e rodadas
  próprias), data da rodada, busca, participantes, países com bandeira e lista por país; check-in pelo app com
  confirmação antes de transmitir. Conta só o que este app ouviu.
- **Mapa:** **agrupar estações próximas** num círculo com a contagem (tocar aproxima; favoritas e seguida ficam
  de fora) e **camada de clima** com temperatura e vento das estações WX (#66, #67), ambas em Camadas.
- **Ferramentas (#69):** botão 🛠 na aba Logs (e "Decodificar" nos detalhes do pacote) com **decodificador de
  pacote** campo a campo e caminho explicado, e **tabela de frequências APRS** por região.
- **Importar do APRSdroid (#70):** Configurações → Backup → Importar aceita o arquivo de preferências (XML) ou o
  perfil (JSON) do APRSdroid; mostra o que foi reconhecido antes de aplicar e nunca importa o passcode.
- Fica para depois: **Android Auto (#68)**, que exige a biblioteca Car App, aprovação de categoria pelo Google e
  teste em carro/DHU.
- Testes de unidade novos: prefixos ITU, acompanhamento de mensagens, APRSdroid, agrupamento, clima, decodificador,
  filtros, trilha e rodadas.

## 0.1.13 — Publicada (10/11/2026, beta; testes item a item pendentes)

Primeira versão pública depois da 0.1.9: inclui tudo das candidatas QA 0.1.10, 0.1.11 e 0.1.12 (abaixo) e as
novidades a seguir.

- **0.1.12 (QA):** expressão regular de ACK/REJ com reply-ack corrigida, evitando que um pacote malformado derrubasse
  a recepção APRS-IS; testes de mensagens, ACK, REJ e reply-ack recebidos.

- **#60 P0:** mensagem que estava "Enviando"/"Aguardando ACK" quando o serviço parou ou o app foi encerrado passa a
  "Interrompida" (✗, com Reenviar), em vez de ficar tentando para sempre; antes, nenhuma retentativa sobrevivia ao
  reinício e o balão permanecia pendente (e imune à retenção). ACK que chegar depois ainda confirma a mensagem.
- **#58.6 Ficha da estação em tela cheia** (substitui o diálogo): cabeçalho com símbolo, indicativo com o SSID
  em destaque, tipo, "ao vivo/inativa" e coordenadas; ações Mensagem, Seguir, Navegar e Favorito; abas
  **Visão geral · Caminho · Telemetria e clima · Bruto**. Tudo calculado a partir dos pacotes guardados na aba Logs
  (sobrevive a reiniciar o app, limitado pela retenção de logs); campo sem dado aparece como "não informado".
  - Visão geral: cartões de posição, grid, distância/rumo a partir de você, velocidade, rumo, altitude (`/A=`), tipo,
    último pacote e total, primeira recepção, transporte, símbolo e PHG; condições WX no topo para estações de clima.
  - **Recepção (24 h):** pacotes, iGates RF que a ouviram (qAR/qAr/qAo/qAO), iGate mais distante e distância,
    último salto (digi ou iGate) e distância, pacotes ouvidos pelo TNC deste aparelho (diretos) separados dos do APRS-IS.
  - **Outros SSIDs** do mesmo operador com "há X"; tocar abre a ficha daquele SSID.
  - **Caminho** do último pacote em linha do tempo: origem, digipeaters que repetiram, alias usados/não usados,
    construção q explicada, iGate e gateway de terceiros, com o número de saltos RF.
  - **Telemetria e clima:** gráficos com mínimo/máximo reais, unidade, horário, lacunas visíveis e valor ao tocar;
    períodos 1 h/6 h/24 h/7 d/30 d; chuva em barras (acumulado, sem interpolar). Telemetria APRS `T#` decodificada com
    PARM./UNIT./EQNS./BITS. (nome, unidade, valor escalonado e bruto, bits com rótulo e última mudança).
  - **Bruto:** pacotes da estação com data, "há X" e meio; tocar copia, botão compartilha todos.
- **#58.6 Ordenação em um toque** na aba Estações: **Tipo · Nome · Distância · Recentes**; tocar de novo no critério
  ativo inverte o sentido, com seta ↑/↓ e nome acessível; escolha salva. Ordem dos tipos: Móvel, Pessoa, Aeronave,
  Embarcação, Estação fixa, Clima, Digipeater, iGate, demais (dentro do grupo, A-Z). Ao ordenar por distância,
  estações sem distância conhecida ficam sempre no fim.
- **#63 Ícones do mapa maiores e nítidos:** símbolos do atlas de alta resolução (células de 128 px) reduzidos com
  filtragem para o tamanho real da tela, com sombra leve; **Configurações → Tela e mapa → Tamanho dos ícones**
  Pequeno (26 dp) / Médio (34 dp, padrão) / Grande (44 dp), aplicado na hora. Rótulo proporcional, área de toque de
  48 dp, estação seguida e favoritas desenhadas por cima. Antes os ícones saíam com 48 px físicos (≈16 dp em telas xxxhdpi).
- Testes de unidade: caminho/q-constructs, telemetria T#/PARM/EQNS/BITS, ficha (recepção, duplicatas, SSIDs), ordenação
  e tamanhos de ícone.

## 0.1.11 — candidata de correção QA (08/11/2026; não publicada)

- **#62 P0:** relato de fechamento do aplicativo após apagar mensagens ou estações na 0.1.10 QA.
- Executar a exclusão no SQLite **antes** de atualizar as listas da interface; em caso de falha, preservar os dados exibidos.
- Apagar mensagens usando um snapshot de IDs, preservando mensagens que cheguem durante a operação; testes de unidade adicionais.
- Registrar erros de exclusão no relatório diagnóstico compartilhável por Sobre → Enviar log.
- **#60 P0:** priorizar APRS-IS verificado para mensagens privadas, com fallback para TNC/RF, evitando TX duplicado por ambos os meios e o bloqueio do envio pela tentativa RF. Diferenciar escrita no transporte de confirmação ACK e registrar tentativas no log de conexão.
- A beta 0.1.10 foi retirada dos downloads oficiais após relato de instabilidade. A 0.1.9 permanece no manifesto como alternativa anterior, mas não é automaticamente instalável sobre 0.1.10.
- **Status:** candidata QA, CI e homologação física de RF/APRS-IS pendentes; não afirmar que as causas raiz foram comprovadas sem stack trace ou teste no dispositivo.


## 0.1.10 — candidata QA (08/11/2026; NÃO publicada)

- **#54/#60:** acrescentado filtro de mensagens dirigidas ao próprio indicativo (`g/BASE/BASE-*`), removendo o atalho regional inválido até haver fix GPS; recepção de mensagens APRS encapsuladas em pacotes de terceiros de iGate e interpretação separada de ID de mensagem/ACK piggyback.
- **Envio e ACK:** ACKs processados na fila de I/O respeitando as autorizações de transmissão; a composição deixa de ficar bloqueada indefinidamente quando não há retorno do serviço. Timeout de interface não garante que o pacote não tenha sido transmitido.
- **#56:** campo de texto com altura mínima e contraste explícito, mesmo com teclado aberto.
- **#57:** um check quando o transporte aceita o pacote; dois checks verdes apenas depois do ACK. Nunca representam leitura.
- **#61:** lixeira na aba Estações, com confirmação de exclusão de todas as estações locais; mensagens, favoritos e configurações preservados.
- **#58:** primeiro parser de relatórios meteorológicos APRS WX convencionais (temperatura, umidade, vento, pressão e chuva), séries temporais da sessão e gráficos na ficha de estação; sem persistência histórica ainda.
- **#59:** regra inicial de sintaxe para indicativo próprio (contra palavras arbitrárias); tabela global oficial de prefixos, exceções nacionais e verificação de atribuição **ainda pendentes**.
- Testes de unidade adicionados para parser WX, filtros, encapsulamento iGate, reply-ack e sintaxe de indicativos.

**PENDÊNCIAS / BLOQUEIOS:** todos os itens dependentes de rádio/TNC e servidor real precisam de homologação; o #52 (digipeater/iGate ativo), o #55 (notificações enriquecidas), a ficha completa #58 (telemetria T#/PARM/UNIT/EQNS/BITS e persistência), e o #59 completo não estão concluídos. Não liberar como estável sem CI verde, APK assinado, provas de TX/ACK e atualização validada do site/OTA.


## 0.1.9 — Publicada (05/11/2026, beta; testes item a item pendentes)

Implementa todos os itens pendentes do backlog. Itens que dependem de hardware (AFSK no ar, adaptadores USB, widget, consumo de bateria) foram testados só em código e precisam de teste físico.

- **#44** Modem AFSK 1200 (Bell 202) pelo áudio do celular, código próprio: recepção com 3 decodificadores em paralelo (alta qualidade) ou 1 (leve), transmissão com TX delay, tom de VOX e volume, tom de teste de 3 s, escolha de entrada/saída (padrão, sem processamento, fone com fio, placa de som USB, Bluetooth), indicador de nível. PTT só por VOX ou interface externa.
- **USB-OTG** TNC KISS por cabo USB: CDC-ACM (Mobilinkd, NinoTNC, rádios com USB nativo), FTDI e CP210x, com permissão, conexão automática ao plugar e velocidade configurável. CH340/PL2303 ainda não.
- **#51** Nova aba **Logs** (depois de Tracker) com todos os pacotes RX/TX de RF e APRS-IS em SQLite: filtros por direção, meio, tipo e texto, pausa, detalhes do pacote, copiar/compartilhar, exportar TXT/CSV, retenção (24 h a 30 dias) e limite de quantidade.
- **#39** Aviso de nova versão: verificação ao abrir/voltar (1 h) e pelo serviço a cada 12 h, notificação Android uma vez por versão, botão ⬆ no topo, "Ignorar esta versão" e estado da verificação em Sobre.
- **#40** Mensagens com data e hora, e tempo decorrido nas de hoje.
- **#41** Apagar mensagens: todas, só boletins/gerais ou só privadas, com contagem e confirmação.
- **#42** Retenção de mensagens com opção "24 h".
- **#43** Boletim automático anunciando a versão uma vez, só pelo APRS-IS verificado (nunca RF); pode ser desligado.
- **#45** Enviar log (diagnóstico anonimizado + último travamento) em Sobre e oferta automática após fechamento inesperado.
- **#46** Widget da tela inicial: APRS-IS/TNC/GPS, rastreador, último beacon, Beacon agora e Rastreador.
- **#47** Balão mostra tentativa N/M e contagem para o próximo reenvio; Reenviar e Cancelar retentativas; tentativas e intervalo configuráveis.
- **#48** Objetos e itens APRS: criar com toque longo no mapa, editar, pausar, repetir (10-60 min), encerrar (killed); enviados pelos meios autorizados.
- **#49** Economia de bateria (desligada, sempre, automática abaixo de X%): GPS menos preciso e intervalos maiores com a tela apagada; cartão Bateria com nível e consumo estimado.
- **#50** Backup e restauração das configurações (JSON), opcionalmente com mensagens; passcode nunca exportado.
- **#6 (restante)** Posição fixa digitada ou por toque longo no mapa, precisão do GPS (alta/equilibrada/baixo consumo) e localização pela rede.
- **Modo carro:** tela simplificada com velocidade grande, conexões, próximo beacon, última mensagem, botões grandes e leitura em voz alta opcional.
- **Rotas:** importar GPX, mostrar no mapa, distância restante e linha direta até a estação seguida.
- Textos novos em português, inglês, espanhol, francês e italiano.
- **Fora desta versão:** download em massa de mapas offline (a política de tiles do OpenStreetMap proíbe).


## 0.1.8 — Publicada (04/11/2026, beta; testes item a item pendentes)

Inclui a 0.1.7 QA (correção do P0 #37). Itens prontos para teste físico; nenhuma baixa sem o OK do mantenedor.

- **#10** Perfis Base/Móvel/Portátil/Somente recepção, cada um com suas escolhas de TX; troca rápida no Rastreador sem iniciar transmissão.
- **#20** Pressão longa no balão: responder com contexto, responder em público (CQ) ou em privado, mensagem direta e copiar.
- **#21** Nova mensagem com busca de indicativo parcial/SSID nas estações (inclusive cache) e no histórico.
- **#2** Filtros combináveis das conversas: direção, meio, situação e período, com a ordem.
- **#26** Histórico de mensagens em SQLite, migrado do `messages.json` (backup mantido), com retenção por prazo e quantidade por categoria; pendentes de ACK nunca são apagadas.
- **#27** Exibição de texto APRS reconhece UTF-8 válido, senão CP1252/Latin-1; controles marcados com "�".
- **#22** Brilho do mapa 50-150% aplicado só aos tiles.
- **#1** Indicativo ao lado do símbolo no mapa e ícone neutro "?" para símbolo desconhecido.
- **#4 / #14** Meus enlaces RF (somente TNC) em lista e no mapa; alcance e recordes RF direto/via digi; camada de cobertura RF.
- **#11** Trilha da estação seguida, painel com velocidade/rumo/distância e aviso de desatualização.
- **#5** Tracklog com cor, espessura, opacidade, retenção configurável e exportação GPX.
- **#6** Ambiguidade 0-4, rumo/velocidade e altitude opcionais, frequência de voz, corner pegging e intervalo parado, seletor visual de símbolo, tela ligada, idade máxima das estações, notificações e monitor configuráveis.
- **#12** Alertas de favoritas (primeira aparição, retorno, posição, RF direto, meu pacote digipeado) com cooldown e horário silencioso.
- **#13** Diagnóstico com transições de conexão, reconexões, ACK pendentes, filtro do monitor e exportação anonimizada.
- **#15** API opcional para outros apps com permissão própria (ver API.md).
- **#38** Removido o aviso de anúncio na abertura (substitui o #18); versão e site em Configurações → Sobre.
- KISS TCP (herdado da 0.1.0). Novos tipos de estação: pessoa, aeronave, embarcação.
- **Pendentes:** USB-OTG, AFSK, mapa offline em massa, modo carro e rotas. Homologação física de todos os itens.


## 0.1.7 — Candidata de homologação (não publicada)

- **P0 #37:** mensagens, beacons e retransmissões usam executor de I/O, sem escrita TCP na thread principal Android.
- Primeiro GPS fix atualiza o filtro APRS-IS na sessão existente; não reinicia login para atualizar posição.
- Primeiro callback de rede não força reconexão; escritor temporariamente indisponível não derruba socket saudável.
- **#33:** lista Estações em linha única: símbolo APRS, indicativo, último contato, descrição, velocidade km/h e distância fixa à direita.
- Testes de velocidade desconhecida/zero e sessão APRS-IS local após transmissão.
- **Pendente:** CI, homologação física com APRS-IS e TNC, e restante do backlog histórico. Não declarar 100% concluído.
## Em desenvolvimento — correção do envio APRS-IS (sem release pública)

- O indicador de APRS-IS é invalidado imediatamente quando a sessão de socket é reiniciada ou encerrada; falhas de escrita solicitam reconexão.
- A interface de mensagens recebe o resultado do serviço, preserva o rascunho em caso de falha e não confunde solicitação de envio com escrita bem-sucedida.
- Erros distinguem TX desabilitado, sessão não verificada, TNC desconectado e falha de transmissão, com traduções nos idiomas disponíveis.
- Necessário CI aprovado, APK QA assinado e homologação física do tráfego APRS-IS/TNC. A escrita no socket **não** significa ACK remoto.


## 0.1.5 — 2026-10-31

- Botão Enviar mensagem com área própria nos detalhes da estação (Mapa ou Estações).
- Mensagens privadas/Geral em ordem cronológica; lista de conversas mais recentes primeiro por padrão.
- Balões de mensagens responsivos, sem limite fixo de 300 dp, com alinhamento preservado.
- Interface compacta ao abrir o teclado: cabeçalho e navegação inferior recolhidos e filtro ocultado sem perda de pesquisa.
- Quando não houver rota TX APRS-IS/TNC autorizada e conectada, preservar rascunho e informar o motivo antes de tentar enviar.
- Rastreador ativado por padrão após configuração/consentimento informado, com opção nas Configurações e persistência do desligamento manual.
- Contabilizar beacons como enviados somente quando transmitidos a algum meio.
- Os demais itens do backlog continuam abertos; transmissão real e interação física precisam de homologação.

## 0.1.4 — 2026-10-31

- O comentário transmitido nos beacons de posição inclui sempre
  `www.PT2VHF.com`, como identificação do projeto, tanto por APRS-IS
  quanto por RF/TNC. Nenhum beacon extra é enviado por esta alteração.
- O domínio não é truncado ao limitar o comentário APRS a 43 caracteres;
  a descrição personalizada é abreviada somente na transmissão, mantendo
  intacta a preferência salva. Variantes de endereço existentes não são
  repetidas e a grafia final é padronizada.
- Testes unitários para comentários vazios, legados, personalizados,
  URLs já presentes, limite de caracteres e montagem do pacote APRS.
- Esta é uma correção pontual: as demais pendências continuam abertas no
  `BACKLOG.md` e precisam de homologação própria.

## 0.1.3 — 2026-10-31 (candidata, aguardando CI e homologação)

- Exibição da **versão instalada** no popup inicial de anúncio do site oficial
  www.PT2VHF.com, independente do aviso de atualização OTA.
- Preparação de atlas de símbolos APRS reais das tabelas primária e secundária, com overlays
  alfanuméricos (licenças/créditos em `THIRD_PARTY_APRS_SYMBOLS.md`).
- Filtros reais e combináveis de estações, classificação ASC/DESC, intervalos de datas,
  distância, origem e favoritas; migração SQLite não destrutiva para `first_seen`.
- Recuperação da vista anterior do mapa (centro e zoom) e botão de minha localização.
- Confirmação de saída, com distinção entre manter ou encerrar o tracker.
- Atualização de última recepção em estações conhecidas mesmo quando o pacote não tem posição.
- **Não é conclusão de todo o backlog**: continuam pendentes testes físicos,
  perfis de operação, USB-OTG, KISS TCP, recursos avançados de RF, offline,
  integrações e demais itens ainda descritos em `BACKLOG.md`.

## 0.1.2 — 2026-10-31

- Persistência SQLite de estações/enlaces e tracklog local; filtros básicos, opções APRS-IS,
  diagnóstico e modos de beacon, com homologações físicas pendentes.


## 0.1.0 - 2026-10-31

- Primeira versão: APRS-IS (servidor configurável, passcode automático, filtro `r/4000`), mapa com estações
  e enlaces RF, mensagens (conversas, CQ, boletins, ACK e notificações), botão Enviar beacon, modo tracker
  com SmartBeaconing em segundo plano, TNC KISS por Bluetooth com monitor, aviso de nova versão e
  "Downloads no site oficial".
- Pendente para versões seguintes: TNC por USB-OTG e KISS TCP, mapa offline, mapa de calor de cobertura,
  modo carro, rotas e recordes RF.
