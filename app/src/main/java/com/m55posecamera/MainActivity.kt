package com.m55posecamera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.m55posecamera.ai.SceneAnalyzer
import com.m55posecamera.camera.M55CameraController
import com.m55posecamera.sensor.DeviceMotionTracker
import com.m55posecamera.ui.CameraScreen
import com.m55posecamera.ui.CameraViewModel
import com.m55posecamera.ui.theme.AccentGold
import com.m55posecamera.ui.theme.CameraBlack
import com.m55posecamera.ui.theme.M55PoseCameraTheme
import com.m55posecamera.ui.theme.TextPrimary
import com.m55posecamera.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {

    private val viewModel: CameraViewModel by viewModels()

    private lateinit var cameraController: M55CameraController
    private lateinit var sceneAnalyzer: SceneAnalyzer
    private lateinit var motionTracker: DeviceMotionTracker

    private var hasCameraPermission by mutableStateOf(false)
    private var isCameraReady by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        cameraController = M55CameraController(this)
        motionTracker = DeviceMotionTracker(this)
        sceneAnalyzer = SceneAnalyzer(
            isFrontCameraProvider = { viewModel.uiState.value.activeLens.isFront },
            onResult = viewModel::onSceneAnalyzed
        )

        hasCameraPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasCameraPermission) {
            initCameraPipeline()
        }

        setContent {
            M55PoseCameraTheme {
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasCameraPermission = granted
                    if (granted) {
                        initCameraPipeline()
                    }
                }

                LaunchedEffect(Unit) {
                    if (!hasCameraPermission) {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                if (hasCameraPermission) {
                    CameraScreen(
                        viewModel = viewModel,
                        cameraController = cameraController,
                        sceneAnalyzer = sceneAnalyzer,
                        motionTracker = motionTracker,
                        isCameraReady = isCameraReady
                    )
                } else {
                    CameraPermissionScreen(
                        onGrantClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                    )
                }
            }
        }
    }

    private fun initCameraPipeline() {
        if (isCameraReady) return
        cameraController.initialize(
            onReady = { isCameraReady = true },
            onError = { err ->
                viewModel.showStatus("Lỗi khởi tạo camera: ${err.localizedMessage ?: "Không xác định"}")
            }
        )
    }

    override fun onResume() {
        super.onResume()
        motionTracker.start()
    }

    override fun onPause() {
        super.onPause()
        motionTracker.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        motionTracker.stop()
        sceneAnalyzer.close()
        cameraController.shutdown()
    }
}

@Composable
private fun CameraPermissionScreen(
    onGrantClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CameraBlack)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = AccentGold,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "M55 PoseCam",
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Ứng dụng chuyên chụp ảnh tối ưu phần cứng Galaxy M55 5G và gợi ý dáng chụp AI hoàn toàn offline. Vui lòng cấp quyền Camera để bắt đầu.",
            color = TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onGrantClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentGold,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = "Cấp quyền Camera",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}
