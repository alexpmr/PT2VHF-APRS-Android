# Política de privacidade – PT2VHF APRS Client

Última atualização: 24/12/2026

O PT2VHF APRS Client é um cliente APRS para radioamadores licenciados, desenvolvido por Alex Rodrigues (PT2VHF).
O app não tem anúncios, não usa SDKs de análise ou rastreamento e não vende dados.

**O que o app envia e para onde**

- **Rede APRS (rádio e APRS-IS):** quando você liga o beacon ou o rastreador, o app transmite seu indicativo,
  sua posição, o comentário e as mensagens que você enviar. Isso é o funcionamento do APRS: essas informações são
  públicas e podem ser vistas por qualquer pessoa e por sites como aprs.fi.
- **Site pt2vhf.com:** o app consulta o site para a lista de estações. Se a opção "Aparecer na lista de estações"
  estiver ligada, envia só o seu indicativo (sem SSID e sem posição). Você pode desligar a opção a qualquer momento.
- **Mapas:** os mapas são baixados de provedores de mapas (como OpenStreetMap), que recebem o endereço IP e a área vista.
- **Busca por lugar no mapa:** só quando você toca em "Buscar lugar", o texto digitado é enviado ao Nominatim do
  OpenStreetMap (nominatim.openstreetmap.org), que recebe o texto e o endereço IP. Nada mais vai junto (nem indicativo,
  nem posição). A busca por indicativo é feita só no aparelho.

**O que fica só no aparelho**

Configurações, mensagens, estações recebidas, logs e trilhas. Desinstalar o app apaga tudo.

**Permissões**

- Localização: para o beacon e para mostrar sua posição no mapa. Usada em primeiro plano, com notificação visível
  enquanto o rastreador estiver ligado.
- Bluetooth e USB: para conectar ao TNC do rádio.
- Microfone: só no modo TNC por áudio (AFSK); o áudio é processado no aparelho e não é gravado nem enviado.
- Notificações: mensagens recebidas e estado do serviço.

**Relatórios de erro**

Só são enviados se você tocar em "Enviar log", pelo app de e-mail ou compartilhamento que escolher.

**Contato:** pelo site https://www.pt2vhf.com

---

# Privacy policy – PT2VHF APRS Client

Last updated: 2026-12-24

PT2VHF APRS Client is an APRS client for licensed radio amateurs, developed by Alex Rodrigues (PT2VHF).
The app has no ads, no analytics or tracking SDKs, and does not sell data.

**What the app sends and where**

- **APRS network (radio and APRS-IS):** when you turn on the beacon or tracker, the app transmits your callsign,
  position, comment and the messages you send. This is how APRS works: this information is public and can be seen
  by anyone and by sites such as aprs.fi.
- **pt2vhf.com:** the app contacts the site for the station list. If "Show me in the station list" is on, it sends
  only your callsign (no SSID, no position). You can turn the option off at any time.
- **Maps:** map tiles are downloaded from map providers (such as OpenStreetMap), which receive your IP address and
  the area viewed.
- **Place search on the map:** only when you tap "Search place", the typed text is sent to OpenStreetMap Nominatim
  (nominatim.openstreetmap.org), which receives the text and your IP address. Nothing else is sent (no callsign, no
  position). Callsign search runs only on the device.

**What stays on the device**

Settings, messages, received stations, logs and tracks. Uninstalling the app deletes everything.

**Permissions**

- Location: for the beacon and to show your position on the map. Used in the foreground, with a visible notification
  while the tracker is on.
- Bluetooth and USB: to connect to the radio's TNC.
- Microphone: only in audio TNC mode (AFSK); audio is processed on the device and never recorded or sent.
- Notifications: received messages and service status.

**Error reports**

Sent only if you tap "Send log", through the e-mail or sharing app you choose.

**Contact:** via https://www.pt2vhf.com
