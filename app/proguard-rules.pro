# R8 do build da Google Play (desde a 1.6). Regras conservadoras: o app quase não usa reflexão,
# mas as bibliotecas abaixo não trazem regras próprias completas.

# Linhas reais nos relatórios de falha da Play (o AAB leva o mapping junto).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# osmdroid: fontes de tiles e camadas criadas por nome/reflexão em partes da biblioteca.
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# Tink (verificação Ed25519 da tela de apoio, #110): a biblioteca traz regras, estas cobrem o protobuf lite.
-keep class com.google.crypto.tink.** { *; }
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite { <fields>; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn com.google.api.client.**
-dontwarn org.joda.time.**
# Tink 1.24 referencia a API HPKE de Androids futuros (fora do compileSdk 36); só é usada se existir.
-dontwarn android.crypto.hpke.**

# ZXing (QR Code do Pix, #110): Java puro.
-keep class com.google.zxing.** { *; }

# BLE/USB/Bluetooth usam só APIs do Android; enums do app salvos por nome (valueOf) ficam inteiros.
-keepclassmembers enum com.pt2vhf.aprs.** { *; }

# API para outros apps (#15): ações e extras públicos documentados em API.md.
-keep class com.pt2vhf.aprs.service.** { public static final java.lang.String *; }
