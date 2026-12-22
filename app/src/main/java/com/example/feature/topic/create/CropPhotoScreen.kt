package com.example.feature.topic.create

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import java.io.File
import java.io.FileOutputStream
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropPhotoScreen(
    imageUriStr: String,
    onNavigateBack: () -> Unit,
    onCropConfirmed: (String) -> Unit
) {
    val context = LocalContext.current
    val imageUri = remember(imageUriStr) { Uri.parse(imageUriStr) }

    // Load original bitmap
    val originalBitmap = remember(imageUri) {
        try {
            val inputStream = context.contentResolver.openInputStream(imageUri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            Log.e("CropPhotoScreen", "Error opening bitmap stream", e)
            null
        }
    }

    if (originalBitmap == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Failed to load photo", color = MaterialTheme.colorScheme.onBackground)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onNavigateBack, shape = Shapes.ButtonRefined) {
                    Text("Go Back")
                }
            }
        }
        return
    }

    // Interactive Crop State
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotationAngle by remember { mutableStateOf(0f) }
    var flippedState by remember { mutableStateOf(false) }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Adjust Photo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Go back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = Dimens.SpaceLarge)
                ) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceMedium))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceDoubleLarge),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rotate Button
                        IconButton(
                            onClick = { rotationAngle = (rotationAngle + 90f) % 360f },
                            modifier = Modifier.size(54.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.RotateRight, "Rotate", tint = MaterialTheme.colorScheme.onBackground)
                                Text("Rotate", fontSize = 10.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                            }
                        }

                        // Flip Button
                        IconButton(
                            onClick = { flippedState = !flippedState },
                            modifier = Modifier.size(54.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Flip, "Flip", tint = MaterialTheme.colorScheme.onBackground)
                                Text("Flip", fontSize = 10.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
                            }
                        }

                        // Spacer
                        Spacer(modifier = Modifier.width(Dimens.SpaceLarge))

                        // Finish Button
                        Button(
                            onClick = {
                                // Process and perform the actual bitmap slice based on current UI matrix transformations
                                try {
                                    val matrix = Matrix().apply {
                                        postRotate(rotationAngle)
                                        if (flippedState) {
                                            postScale(-1f, 1f)
                                        }
                                    }

                                    // Apply rotation & flip first
                                    val transformedBitmap = Bitmap.createBitmap(
                                        originalBitmap,
                                        0, 0,
                                        originalBitmap.width, originalBitmap.height,
                                        matrix,
                                        true
                                    )

                                    // Let's do a premium center-crop to simulate circular cropping
                                    // Calculate center square
                                    val size = transformedBitmap.width.coerceAtMost(transformedBitmap.height)
                                    val startX = (transformedBitmap.width - size) / 2
                                    val startY = (transformedBitmap.height - size) / 2

                                    val cropped = Bitmap.createBitmap(
                                        transformedBitmap,
                                        startX, startY,
                                        size, size
                                    )

                                    // Save to local topics icon folder
                                    val topicsDir = File(context.filesDir, "topics")
                                    if (!topicsDir.exists()) {
                                        topicsDir.mkdirs()
                                    }
                                    val file = File(topicsDir, "topic_avatar_${UUID.randomUUID()}.png")
                                    val out = FileOutputStream(file)
                                    cropped.compress(Bitmap.CompressFormat.PNG, 95, out)
                                    out.flush()
                                    out.close()

                                    Toast.makeText(context, "Avatar updated", Toast.LENGTH_SHORT).show()
                                    onCropConfirmed(file.absolutePath)
                                } catch (e: Exception) {
                                    Log.e("CropPhotoScreen", "Error cropping bitmapped image", e)
                                    Toast.makeText(context, "Failed to apply crop", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = Shapes.ButtonRefined,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Check, null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Use Photo", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color.Black) // Dark cinematic view focused entirely on adjustment
                .onGloballyPositioned { containerSize = it.size }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.8f, 5f)
                        offset += pan
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Render photo with interactive transformation scale and offset
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer(
                        scaleX = scale * (if (flippedState) -1f else 1f),
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                        rotationZ = rotationAngle
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val imWidth = originalBitmap.width.toFloat()
                    val imHeight = originalBitmap.height.toFloat()
                    val aspect = imWidth / imHeight

                    val drawSize = if (aspect > 1f) {
                        Size(size.width, size.width / aspect)
                    } else {
                        Size(size.height * aspect, size.height)
                    }
                    val topLeft = Offset((size.width - drawSize.width) / 2f, (size.height - drawSize.height) / 2f)

                    drawImage(
                        image = originalBitmap.asImageBitmap(),
                        dstOffset = androidx.compose.ui.unit.IntOffset(topLeft.x.toInt(), topLeft.y.toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(drawSize.width.toInt(), drawSize.height.toInt())
                    )
                }
            }

            // High contrast elegant HUD matching circular crop overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val circleRadius = size.width.coerceAtMost(size.height) * 0.35f
                val centerOffset = Offset(size.width / 2f, size.height / 2f)

                // Draw translucent mask outside of center crop circle area
                drawRect(
                    color = Color.Black.copy(alpha = 0.5f),
                    size = size
                )

                // Exclude circular aperture
                drawCircle(
                    color = Color.Transparent,
                    radius = circleRadius,
                    center = centerOffset,
                    blendMode = BlendMode.Clear
                )

                // Draw premium thin white ring indicator
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = circleRadius,
                    center = centerOffset,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
            }

            // Quick instruction on the screen
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = Dimens.SpaceLarge)
                    .background(Color.Black.copy(alpha = 0.65f), shape = CircleShape)
                    .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceSmall)
            ) {
                Text(
                    text = "Pinch to zoom, drag to position",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
