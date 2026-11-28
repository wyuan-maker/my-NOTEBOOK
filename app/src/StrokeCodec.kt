package com.example.notebook.data.local

import androidx.compose.ui.geometry.Offset
import java.nio.ByteBuffer
import java.nio.ByteOrder

object StrokeCodec {
    fun encode(points: List<Offset>, pressures: List<Float> = emptyList()): ByteArray {
        val buffer = ByteBuffer.allocate(4 + points.size * 12).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(points.size)
        points.forEachIndexed { index, point ->
            buffer.putFloat(point.x)
            buffer.putFloat(point.y)
            buffer.putFloat(pressures.getOrElse(index) { 1f })
        }
        return buffer.array()
    }

    fun decode(data: ByteArray): Pair<List<Offset>, List<Float>> {
        val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        val count = buffer.int
        val hasPressure = buffer.remaining() >= count * 12
        val points = mutableListOf<Offset>()
        val pressures = mutableListOf<Float>()
        repeat(count) {
            points += Offset(buffer.float, buffer.float)
            pressures += if (hasPressure) buffer.float else 1f
        }
        return points to pressures
    }
}
