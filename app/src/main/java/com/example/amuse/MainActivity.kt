package com.example.amuse

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.platform.LocalSpatialConfiguration
import androidx.xr.compose.spatial.ContentEdge
import androidx.xr.compose.spatial.Orbiter
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.layout.SpatialRoundedCornerShape
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.width

//import androidx.xr.compose.spatial.MovePolicy
//import androidx.xr.compose.spatial.ResizePolicy



// Key Imports for Hand Tracking
// Remove your old arcore.HandJointType import and use these:
import androidx.xr.arcore.Hand
import androidx.xr.arcore.HandJointType
import androidx.xr.compose.subspace.MovePolicy
import androidx.xr.compose.subspace.ResizePolicy
import androidx.xr.runtime.TrackingState  // Required for checking hand status
import androidx.xr.runtime.Config
import androidx.xr.runtime.Session
import com.example.amuse.ui.theme.AmuseTheme
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.ActivityResultLauncher
// For Compose specifically, use this if registering inside a Composable
import androidx.activity.compose.rememberLauncherForActivityResult
import kotlinx.coroutines.flow.collectLatest


class MainActivity : ComponentActivity() {

    @SuppressLint("RestrictedApi")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AmuseTheme {
                val spatialConfiguration = LocalSpatialConfiguration.current

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    // You can log or handle the result here if needed
                }

                // 2. Request permission on first launch
                LaunchedEffect(Unit) {
                    // Use the name you defined above
                    permissionLauncher.launch("android.permission.HAND_TRACKING")
                }

                if (LocalSpatialCapabilities.current.isSpatialUiEnabled) {
                    Subspace {
                        MySpatialContent(
                            onRequestHomeSpaceMode = spatialConfiguration::requestHomeSpaceMode
                        )
                    }
                } else {
                    My2DContent(onRequestFullSpaceMode = spatialConfiguration::requestFullSpaceMode)
                }
            }
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
fun MySpatialContent(onRequestHomeSpaceMode: () -> Unit) {
    val session = LocalSession.current

    // 1. Configure the session correctly using HandTrackingMode
    LaunchedEffect(session) {
        session?.let { xrSession ->
            // Docs: "To receive hand data, configure the session and set the HandTrackingMode.BOTH mode"
            // Note: We use .copy() as the config object is immutable
            val newConfig = xrSession.config.copy(
                handTracking = Config.HandTrackingMode.BOTH
            )
            xrSession.configure(newConfig)
        }
    }


    SpatialPanel(SubspaceModifier.width(1280.dp).height(800.dp),
            dragPolicy = MovePolicy(),
            resizePolicy = ResizePolicy(shouldMaintainAspectRatio = false)
    ) {

        Surface {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(48.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MainContent()

                var handStatus by remember { mutableStateOf("Waiting for hand data...") }

                // 2. Collect Hand Data (ARCore API)
                LaunchedEffect(session) {
                    session?.let { xrSession ->
                        // Hand.left(session) returns a Flow<Hand.State>
                        Hand.left(xrSession)?.state?.collect { handState ->
                            // Check for a specific joint to confirm tracking quality
                            val hasPalm = handState.handJoints.containsKey(HandJointType.HAND_JOINT_TYPE_PALM)

                            handStatus = if (hasPalm) {
                                "Left Hand Tracked ✅"
                            } else {
                                "Left Hand Visible but not fully tracked"
                            }
                        }
                    }
                }
                // 2. Collect Hand Data (Fixed for alpha09)
//                LaunchedEffect(session) {
//                    session?.let { xrSession ->
//                        Hand.left(xrSession)?.state?.collect { handState ->
//                            // Use the full Enum class name for the comparison
//                            val isTracked = handState.trackingState == TrackingState.TRACKED
//
//                            // Use the full Enum constant name for the joint map
//                            val hasPalm = handState.handJoints.containsKey(HandJointType.HAND_JOINT_TYPE_PALM)
//
//                            handStatus = if (isTracked && hasPalm) {
//                                "Left Hand Tracked ✅"
//                            } else {
//                                "Left Hand Visible but not fully tracked"
//                            }
//                        }
//                    }
//                }
                Text(
                    text = "Hand Tracking Status:",
                    modifier = Modifier.padding(top = 24.dp)
                )
                Text(
                    text = handStatus,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        Orbiter(
            position = ContentEdge.Top,
            offset = 20.dp,
            alignment = Alignment.End,
            shape = SpatialRoundedCornerShape(CornerSize(28.dp))
        ) {
            HomeSpaceModeIconButton(
                onClick = onRequestHomeSpaceMode,
                modifier = Modifier.size(56.dp)
            )
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
fun My2DContent(onRequestFullSpaceMode: () -> Unit) {
    Surface {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MainContent(modifier = Modifier.padding(48.dp))
            if (!LocalInspectionMode.current && LocalSession.current != null) {
                FullSpaceModeIconButton(
                    onClick = onRequestFullSpaceMode,
                    modifier = Modifier.padding(32.dp)
                )
            }
        }
    }
}

@Composable
fun MainContent(modifier: Modifier = Modifier) {
    Text(text = stringResource(R.string.hello_android_xr), modifier = modifier)
}

@Composable
fun FullSpaceModeIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            painter = painterResource(id = R.drawable.ic_full_space_mode_switch),
            contentDescription = stringResource(R.string.switch_to_full_space_mode)
        )
    }
}

@Composable
fun HomeSpaceModeIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalIconButton(onClick = onClick, modifier = modifier) {
        Icon(
            painter = painterResource(id = R.drawable.ic_home_space_mode_switch),
            contentDescription = stringResource(R.string.switch_to_home_space_mode)
        )
    }
}

@PreviewLightDark
@Composable
fun My2dContentPreview() {
    AmuseTheme {
        My2DContent(onRequestFullSpaceMode = {})
    }
}

@Preview(showBackground = true)
@Composable
fun FullSpaceModeIconButtonPreview() {
    AmuseTheme {
        FullSpaceModeIconButton(onClick = {})
    }
}

@PreviewLightDark
@Composable
fun HomeSpaceModeIconButtonPreview() {
    AmuseTheme {
        HomeSpaceModeIconButton(onClick = {})
    }
}