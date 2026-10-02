package com.pro.neurotune

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pro.neurotune.service.MusicService
import com.pro.neurotune.ui.views.NeuroTuneHomeView
import com.pro.neurotune.ui.views.NeuroTuneViewModel
import com.pro.neurotune.ui.views.SongEvent
import com.pro.neurotune.ui.views.login_screen.LoginView
import com.pro.neurotune.ui.views.login_screen.LoginViewModel
import com.pro.neurotune.ui.views.signup_screen.SignUpView
import com.pro.neurotune.ui.views.signup_screen.SignUpViewModel
import com.pro.neurotune.ui.views.song_screen.PlayerState
import com.pro.neurotune.ui.views.song_screen.SongScreen
import com.pro.neurotune.utils.musicUtils.sendMusicAction
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: NeuroTuneViewModel by viewModels()
    private val loginViewModel: LoginViewModel by viewModels()
    private val signUpViewModel: SignUpViewModel by viewModels()
    private var musicService: MusicService? = null
    private var isServiceBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.MusicBinder
            musicService = binder.getService()
            isServiceBound = true

            viewModel.startProgressUpdates(
                getPosition = { musicService?.getCurrentPosition() ?: 0L },
                getDuration = { musicService?.getDuration() ?: 0L },
                isPlaying = { musicService?.isPlaying() == true }
            )
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isServiceBound = false
            musicService = null
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.permissionGranted.value = true
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (!isGranted) {
                // You should handle this case explicitly
                Log.e("Permission", "Notification permission denied")
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissionForExternalStorage()
        requestPermissionForNotification()
        setContent {
            val navController = rememberNavController()
            NavHost(navController = navController, startDestination = "Login") {

                composable("Login") {
                    LoginView(
                        viewModel = loginViewModel,
                        onLoginSuccess = {
                            navController.navigate("NeuroTuneOffline") {
                                popUpTo("Login") { inclusive = true }
                            }
                        },
                        onSignUpClick = { navController.navigate("SignUp") }
                    )
                }

                composable("SignUp") {
                    SignUpView(
                        viewModel = signUpViewModel,
                        onSignUpSuccess = {
                            navController.navigate("NeuroTuneOffline") {
                                popUpTo("SignUp") { inclusive = true }
                            }
                        },
                        onLoginClick = { navController.popBackStack() }
                    )
                }

                composable("NeuroTuneOffline") {
                    NeuroTuneHomeView(
                        viewModel,
                        onSongClick = { song ->
                            sendMusicAction(this@MainActivity,"PLAY",song.data)
                            viewModel.updateMusicControllerState(viewModel.musicControllerUiState.copy(
                                currentSong = song,
                                playerState = PlayerState.PLAYING))
                            navController.navigate("SongScreen")
                        }
                    )
                }

                composable("SongScreen") {
                            val musicUiState = viewModel.musicControllerUiState
                            SongScreen(
                                onEvent = { event ->
                                    onSongEvent(event)
                                          },
                                ui = musicUiState,
                                onBack = { navController.popBackStack() }
                            )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Intent(this, MusicService::class.java).also {
            bindService(it, serviceConnection, BIND_AUTO_CREATE)
        }
    }

    override fun onStop() {
        super.onStop()
        if (isServiceBound) {
            unbindService(serviceConnection)
            isServiceBound = false
        }
    }

    private fun requestPermissionForExternalStorage() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            Manifest.permission.READ_MEDIA_AUDIO
        else
            Manifest.permission.READ_EXTERNAL_STORAGE

        if (ContextCompat.checkSelfPermission(
                this,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.permissionGranted.value = true
        } else {
            permissionLauncher.launch(permission)
        }
    }


    fun onSongEvent(event: SongEvent) {
        when (event) {
            SongEvent.PauseSong -> {
                sendMusicAction(this@MainActivity,"PAUSE")
                viewModel.updateMusicControllerState(
                    viewModel.musicControllerUiState.copy(
                        playerState = PlayerState.PAUSED)
                )
            }
            SongEvent.ResumeSong -> {
                sendMusicAction(this@MainActivity,"RESUME")
                viewModel.updateMusicControllerState(
                    viewModel.musicControllerUiState.copy(
                        playerState = PlayerState.PLAYING
                    )
                )
            }
            is SongEvent.SeekSongToPosition -> {
                musicService?.seekTo(event.position)
            }
            SongEvent.SkipToNextSong -> println("Skip Clicked")
            SongEvent.SkipToPreviousSong -> println("Previous Clicked")
        }
    }

    private fun requestPermissionForNotification(){
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }
}

