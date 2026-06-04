package com.efe.figmaView.toolwindow

import com.intellij.ui.jcef.JBCefAppRequiredArgumentsProvider


class JcefArgumentsProvider : JBCefAppRequiredArgumentsProvider {

    override val options: List<String>
        get() = listOf(
            "--disable-smooth-scrolling",
            "--num-raster-threads=4",
            "--use-angle=gl",
            "--enable-gpu",
            "--ignore-gpu-blocklist",
            "--enable-zero-copy",
            "--enable-gpu-rasterization",
            "--enable-oop-rasterization",
            "--enable-native-gpu-memory-buffers",
            "--disable-background-timer-throttling",
            "--enable-pinch",
            "--enable-features=CanvasOopRasterization",
            "--enable-smooth-scrolling",
            "--enable-features=VizScrollPrediction",
        )
}