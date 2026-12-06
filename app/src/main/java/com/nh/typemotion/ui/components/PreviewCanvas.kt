package com.nh.typemotion.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.typemotion.engine.FrameCompositor
import com.nh.typemotion.engine.Timebase
import com.nh.typemotion.model.Project
import com.nh.typemotion.ui.theme.TypeMotionColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProjectPreviewViewport(
    project: Project?,
    playheadUs: Long,
    compositor: FrameCompositor,
    modifier: Modifier = Modifier,
    previewShortSidePx: Int = 480
) {
    val ratio = project?.let {
        it.aspectRatio.widthRatio.toFloat() / it.aspectRatio.heightRatio.toFloat()
    } ?: (16f / 9f)

    var frameBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(project, playheadUs) {
        if (project == null) {
            frameBitmap = null
            return@LaunchedEffect
        }
        val (w, h) = project.canvasDimensions(previewShortSidePx)
        val rendered = withContext(Dispatchers.Default) {
            compositor.renderFrame(project, playheadUs, w, h)
        }
        frameBitmap = rendered
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TypeMotionColors.PreviewDark)
            .border(1.dp, TypeMotionColors.CardBorder, RoundedCornerShape(16.dp))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio.coerceIn(0.45f, 2.2f))
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val bmp = frameBitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Live Preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            if (project != null) {
                Text(
                    text = Timebase.formatTimecode(playheadUs),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
