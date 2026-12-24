# Envio automático do AAB ao Google Play

O workflow `.github/workflows/play-bundle.yml` (copiado do `alexpmr/sdr-android`) compila o build da Play
(`-Pplay=true`), assina com a chave de upload, confere e lança o AAB numa faixa de **teste**. Produção nunca:
o script recusa outra faixa e a conta de serviço não tem permissão de produção no Play Console.

## Como usar

1. Suba `appVersionName`/`appVersionCode` em `app/build.gradle.kts` (o Play recusa versionCode repetido).
2. Escreva as novidades em `docs/play/novidades-pt-BR.txt` (1 a 500 caracteres) e mescle na `main`.
3. Em **Actions → AAB assinado para o Google Play → Run workflow**, escolha `internal` (teste interno),
   `alpha` (teste fechado) ou `nenhuma` (só gera o artefato `google-play-aab`).

O envio só roda na `main`. Promover para produção continua sendo feito à mão no Play Console.

## Acesso sem chave (OIDC)

- Conta de serviço: `play-publisher@sdr-tool-play.iam.gserviceaccount.com` (projeto Google Cloud `sdr-tool-play`,
  número 974895122799), a mesma do SDR Tool.
- Pool `github`, provedor `pt2vhf-aprs-android`, aceito só para o repositório `alexpmr/PT2VHF-APRS-Android`
  (repository_id 1440289872) na `refs/heads/main`.
- No Play Console a conta vê só os apps liberados a ela e, neste app, lança apenas em teste interno e fechado.

## Segredos

`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` e `ANDROID_KEY_PASSWORD`, os mesmos
usados pelo `android.yml`. A chave e as senhas nunca entram no repositório.
