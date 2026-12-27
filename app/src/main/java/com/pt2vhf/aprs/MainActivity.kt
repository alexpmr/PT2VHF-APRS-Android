package com.pt2vhf.aprs

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.pt2vhf.aprs.data.AprsRepository
import com.pt2vhf.aprs.data.Settings
import com.pt2vhf.aprs.service.AprsService
import com.pt2vhf.aprs.ui.App
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Reinicia o serviço com as permissões concedidas (GPS, Bluetooth, notificações).
        AprsService.send(this, AprsService.ACTION_RELOAD)
    }

    // Build da Play: verifica versão nova na loja a cada abertura (In-App Updates, fluxo flexível).
    private var playUpdates: AppUpdateManager? = null
    private val playUpdateFlow = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
    private val playInstallListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) playUpdateReady.value = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // #75: a janela abre com o tema azul do banner; o app volta ao tema normal antes de desenhar.
        setTheme(R.style.Theme_Pt2vhf)
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = "PT2VHF-APRS-Android/${BuildConfig.VERSION_NAME}"
        Configuration.getInstance().osmdroidBasePath = filesDir
        AprsRepository.init(this)
        requestPermissions()
        if (Settings.load(this).configured) AprsService.send(this, AprsService.ACTION_RELOAD)
        if (intent?.getBooleanExtra(EXTRA_SHOW_UPDATE, false) == true) showUpdateRequests.value = showUpdateRequests.value + 1
        // #56/#28: sem isso o Compose não recebe a altura do teclado (WindowInsets.ime = 0) e o cabeçalho
        // e a barra inferior continuavam na tela, esmagando o campo de escrever a mensagem.
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { App(onExit = { finish() }) }
        if (!BuildConfig.SELF_UPDATE && savedInstanceState == null) checkPlayUpdate()
    }

    private fun checkPlayUpdate() {
        val manager = runCatching { AppUpdateManagerFactory.create(this) }.getOrNull() ?: return
        playUpdates = manager
        manager.registerListener(playInstallListener)
        completePlayUpdate = { runCatching { manager.completeUpdate() } }
        manager.appUpdateInfo.addOnSuccessListener { info ->
            when {
                info.installStatus() == InstallStatus.DOWNLOADED -> playUpdateReady.value = true
                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> runCatching {
                    manager.startUpdateFlowForResult(info, playUpdateFlow,
                        AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build())
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Baixou com o app em segundo plano: oferece reiniciar ao voltar.
        playUpdates?.appUpdateInfo?.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) playUpdateReady.value = true
        }
    }

    override fun onDestroy() {
        playUpdates?.unregisterListener(playInstallListener)
        super.onDestroy()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_SHOW_UPDATE, false)) showUpdateRequests.value = showUpdateRequests.value + 1
    }

    companion object {
        /** #39: a notificação de nova versão abre o app já com o aviso. */
        const val EXTRA_SHOW_UPDATE = "show_update"
        val showUpdateRequests = kotlinx.coroutines.flow.MutableStateFlow(0)
        /** #75: banner só na abertura a frio; rotação, volta do segundo plano e notificação não repetem. */
        var bannerShown = false
        /** Build da Play: atualização da loja já baixada, esperando reiniciar o app. */
        val playUpdateReady = kotlinx.coroutines.flow.MutableStateFlow(false)
        var completePlayUpdate: () -> Unit = {}
    }

    fun requestPermissions() {
        val wanted = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) wanted += Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= 31) wanted += Manifest.permission.BLUETOOTH_CONNECT
        permissions.launch(wanted.toTypedArray())
    }
}
