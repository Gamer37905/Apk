package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.AvatarAppearance
import com.example.model.AvatarCatalog
import com.example.model.VehicleSpec
import kotlin.math.sin

/**
 * Draws a stylized, rounded cartoon character (non-realistic, non-blocky)
 * or cartoon vehicle with the character riding inside.
 */
fun DrawScope.drawCartoonAvatar(
    center: Offset,
    scale: Float,
    appearance: AvatarAppearance,
    walkPhase: Float,
    isMoving: Boolean,
    facingAngleRad: Float,
    activeVehicle: VehicleSpec? = null
) {
    val skin = Color(AvatarCatalog.skinColors.getOrElse(appearance.skinIndex) { AvatarCatalog.skinColors[1] })
    val hairColor = Color(AvatarCatalog.hairColors.getOrElse(appearance.hairColorIndex) { AvatarCatalog.hairColors[0] })
    val outfitColor = Color(AvatarCatalog.outfitColors.getOrElse(appearance.outfitColorIndex) { AvatarCatalog.outfitColors[0] })
    val outline = Color(0xFF0A101A)

    if (activeVehicle != null) {
        val primary = Color(activeVehicle.primaryHex)
        val accent = Color(activeVehicle.accentHex)
        val angleDeg = Math.toDegrees(facingAngleRad.toDouble()).toFloat()
        val hoverBob = if (isMoving) sin(walkPhase * 1.4f) * 2.5f * scale else 0f

        rotate(degrees = angleDeg, pivot = center) {
            val carW = 58f * scale
            val carH = 34f * scale
            val topLeft = Offset(center.x - carW / 2f, center.y - carH / 2f + hoverBob)

            // Shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(topLeft.x + 3f * scale, topLeft.y + 5f * scale),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(14f * scale, 14f * scale)
            )
            // Wheels (unless scooter)
            if (activeVehicle.id != "cyber_scooter") {
                val wheelColor = Color(0xFF1E293B)
                drawRoundRect(wheelColor, Offset(topLeft.x + 8f * scale, topLeft.y - 3f * scale), Size(12f * scale, 5f * scale), CornerRadius(3f * scale, 3f * scale))
                drawRoundRect(wheelColor, Offset(topLeft.x + carW - 20f * scale, topLeft.y - 3f * scale), Size(12f * scale, 5f * scale), CornerRadius(3f * scale, 3f * scale))
                drawRoundRect(wheelColor, Offset(topLeft.x + 8f * scale, topLeft.y + carH - 2f * scale), Size(12f * scale, 5f * scale), CornerRadius(3f * scale, 3f * scale))
                drawRoundRect(wheelColor, Offset(topLeft.x + carW - 20f * scale, topLeft.y + carH - 2f * scale), Size(12f * scale, 5f * scale), CornerRadius(3f * scale, 3f * scale))
            }
            // Cartoon car body
            drawRoundRect(
                color = primary,
                topLeft = topLeft,
                size = Size(carW, carH),
                cornerRadius = CornerRadius(13f * scale, 13f * scale)
            )
            drawRoundRect(
                color = outline,
                topLeft = topLeft,
                size = Size(carW, carH),
                cornerRadius = CornerRadius(13f * scale, 13f * scale),
                style = Stroke(width = 2.4f * scale)
            )
            // Racing stripe & windshield
            drawRoundRect(
                color = accent.copy(alpha = 0.85f),
                topLeft = Offset(topLeft.x + 6f * scale, center.y - 3f * scale + hoverBob),
                size = Size(carW - 12f * scale, 6f * scale),
                cornerRadius = CornerRadius(3f * scale, 3f * scale)
            )
            drawRoundRect(
                color = Color(0xFFBAE6FD).copy(alpha = 0.75f),
                topLeft = Offset(center.x + 4f * scale, center.y - 10f * scale + hoverBob),
                size = Size(12f * scale, 20f * scale),
                cornerRadius = CornerRadius(5f * scale, 5f * scale)
            )
            // Headlights
            drawCircle(
                color = Color(0xFFFEF08A),
                radius = 3.2f * scale,
                center = Offset(topLeft.x + carW - 3f * scale, topLeft.y + 8f * scale)
            )
            drawCircle(
                color = Color(0xFFFEF08A),
                radius = 3.2f * scale,
                center = Offset(topLeft.x + carW - 3f * scale, topLeft.y + carH - 8f * scale)
            )
        }
    }

    val bob = if (isMoving && activeVehicle == null) sin(walkPhase * 2f) * 2.6f * scale else 0f
    val swing = if (isMoving && activeVehicle == null) sin(walkPhase) * 6f * scale else 0f
    val cY = center.y + bob

    if (activeVehicle == null) {
        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.32f),
            topLeft = Offset(center.x - 15f * scale, center.y + 18f * scale),
            size = Size(30f * scale, 10f * scale)
        )

        // Cartoon Legs & Shoes
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(center.x - 9f * scale, cY + 10f * scale + swing * 0.45f),
            size = Size(7f * scale, 11f * scale),
            cornerRadius = CornerRadius(3.5f * scale, 3.5f * scale)
        )
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(center.x + 2f * scale, cY + 10f * scale - swing * 0.45f),
            size = Size(7f * scale, 11f * scale),
            cornerRadius = CornerRadius(3.5f * scale, 3.5f * scale)
        )

        // Cartoon Arms
        drawRoundRect(
            color = outfitColor,
            topLeft = Offset(center.x - 17f * scale, cY - 2f * scale - swing * 0.5f),
            size = Size(6.5f * scale, 14f * scale),
            cornerRadius = CornerRadius(3.5f * scale, 3.5f * scale)
        )
        drawRoundRect(
            color = outfitColor,
            topLeft = Offset(center.x + 10.5f * scale, cY - 2f * scale + swing * 0.5f),
            size = Size(6.5f * scale, 14f * scale),
            cornerRadius = CornerRadius(3.5f * scale, 3.5f * scale)
        )
        // Hands
        drawCircle(skin, 3.2f * scale, Offset(center.x - 13.8f * scale, cY + 12f * scale - swing * 0.5f))
        drawCircle(skin, 3.2f * scale, Offset(center.x + 13.8f * scale, cY + 12f * scale + swing * 0.5f))

        // Rounded Cartoon Torso / Outfit
        drawRoundRect(
            color = outfitColor,
            topLeft = Offset(center.x - 11.5f * scale, cY - 4f * scale),
            size = Size(23f * scale, 18f * scale),
            cornerRadius = CornerRadius(8f * scale, 8f * scale)
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(center.x - 11.5f * scale, cY - 4f * scale),
            size = Size(23f * scale, 18f * scale),
            cornerRadius = CornerRadius(8f * scale, 8f * scale),
            style = Stroke(width = 2f * scale)
        )

        // Outfit Style Details
        when (appearance.outfitIndex) {
            0 -> { // Cyber Hoodie pocket & zipper
                drawLine(Color.White.copy(alpha = 0.7f), Offset(center.x, cY - 2f * scale), Offset(center.x, cY + 11f * scale), strokeWidth = 1.6f * scale)
            }
            1 -> { // Mechanic overalls strap
                drawRect(Color(0xFFFBBF24), Offset(center.x - 6f * scale, cY - 3f * scale), Size(3f * scale, 14f * scale))
                drawRect(Color(0xFFFBBF24), Offset(center.x + 3f * scale, cY - 3f * scale), Size(3f * scale, 14f * scale))
            }
            2 -> { // Racer stripes
                drawRect(Color.White, Offset(center.x - 10f * scale, cY + 3f * scale), Size(20f * scale, 3f * scale))
            }
            3 -> { // CEO tie
                drawRect(Color(0xFFF43F5E), Offset(center.x - 2f * scale, cY - 2f * scale), Size(4f * scale, 11f * scale))
            }
            else -> { // Neon tracksuit glow trim
                drawRoundRect(Color(0xFF00E5FF), Offset(center.x - 8f * scale, cY), Size(16f * scale, 10f * scale), CornerRadius(4f * scale, 4f * scale), style = Stroke(width = 1.6f * scale))
            }
        }
    }

    // Expressive Cartoon Head (always visible, slightly smaller when inside car)
    val headScale = if (activeVehicle != null) 0.78f * scale else scale
    val headY = if (activeVehicle != null) center.y - 2f * scale else cY - 14f * scale
    val headRadius = 13.5f * headScale

    // Head circle
    drawCircle(color = skin, radius = headRadius, center = Offset(center.x, headY))
    drawCircle(color = outline, radius = headRadius, center = Offset(center.x, headY), style = Stroke(width = 2f * headScale))

    // Expressive Cartoon Eyes + Smile
    drawCircle(Color(0xFF0F172A), 2.3f * headScale, Offset(center.x - 4.8f * headScale, headY - 0.5f * headScale))
    drawCircle(Color(0xFF0F172A), 2.3f * headScale, Offset(center.x + 4.8f * headScale, headY - 0.5f * headScale))
    drawCircle(Color.White, 0.9f * headScale, Offset(center.x - 4.2f * headScale, headY - 1.3f * headScale))
    drawCircle(Color.White, 0.9f * headScale, Offset(center.x + 5.4f * headScale, headY - 1.3f * headScale))
    // Smile arc
    drawArc(
        color = Color(0xFF7C2D12),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(center.x - 4.5f * headScale, headY + 2f * headScale),
        size = Size(9f * headScale, 5.5f * headScale),
        style = Stroke(width = 1.6f * headScale)
    )

    // Cartoon Hair Styles
    when (appearance.hairIndex) {
        0 -> { // Spiky
            val path = Path().apply {
                moveTo(center.x - 13f * headScale, headY - 5f * headScale)
                lineTo(center.x - 8f * headScale, headY - 19f * headScale)
                lineTo(center.x - 2f * headScale, headY - 13f * headScale)
                lineTo(center.x + 3f * headScale, headY - 21f * headScale)
                lineTo(center.x + 8f * headScale, headY - 13f * headScale)
                lineTo(center.x + 13f * headScale, headY - 6f * headScale)
                close()
            }
            drawPath(path, hairColor)
        }
        1 -> { // Side Sweep
            drawArc(
                color = hairColor,
                startAngle = 175f,
                sweepAngle = 195f,
                useCenter = true,
                topLeft = Offset(center.x - 14.5f * headScale, headY - 15.5f * headScale),
                size = Size(29f * headScale, 19f * headScale)
            )
        }
        2 -> { // Curly Puff
            drawCircle(hairColor, 7f * headScale, Offset(center.x - 7f * headScale, headY - 11f * headScale))
            drawCircle(hairColor, 8.5f * headScale, Offset(center.x, headY - 13.5f * headScale))
            drawCircle(hairColor, 7f * headScale, Offset(center.x + 7f * headScale, headY - 11f * headScale))
        }
        3 -> { // Tech Mohawk
            drawRoundRect(
                color = hairColor,
                topLeft = Offset(center.x - 4f * headScale, headY - 21f * headScale),
                size = Size(8f * headScale, 13f * headScale),
                cornerRadius = CornerRadius(4f * headScale, 4f * headScale)
            )
        }
        else -> { // Classic Bob
            drawArc(
                color = hairColor,
                startAngle = 160f,
                sweepAngle = 220f,
                useCenter = true,
                topLeft = Offset(center.x - 15f * headScale, headY - 15f * headScale),
                size = Size(30f * headScale, 22f * headScale)
            )
        }
    }

    // Accessories
    when (appearance.accessoryIndex) {
        1 -> { // Neon Shades
            drawRoundRect(
                color = Color(0xFF00E5FF).copy(alpha = 0.88f),
                topLeft = Offset(center.x - 11f * headScale, headY - 4f * headScale),
                size = Size(22f * headScale, 6.5f * headScale),
                cornerRadius = CornerRadius(3f * headScale, 3f * headScale)
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(center.x - 11f * headScale, headY - 4f * headScale),
                size = Size(22f * headScale, 6.5f * headScale),
                cornerRadius = CornerRadius(3f * headScale, 3f * headScale),
                style = Stroke(width = 1.5f * headScale)
            )
        }
        2 -> { // Beanie Cap
            drawArc(
                color = Color(0xFFF59E0B),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - 14f * headScale, headY - 18f * headScale),
                size = Size(28f * headScale, 16f * headScale)
            )
            drawRoundRect(
                color = Color(0xFFD97706),
                topLeft = Offset(center.x - 14.5f * headScale, headY - 11f * headScale),
                size = Size(29f * headScale, 4.5f * headScale),
                cornerRadius = CornerRadius(2f * headScale, 2f * headScale)
            )
        }
        3 -> { // Pro Headset
            drawArc(
                color = Color(0xFF38BDF8),
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = false,
                topLeft = Offset(center.x - 15.5f * headScale, headY - 15.5f * headScale),
                size = Size(31f * headScale, 24f * headScale),
                style = Stroke(width = 3f * headScale)
            )
            drawCircle(Color(0xFF00E5FF), 4.2f * headScale, Offset(center.x - 14.5f * headScale, headY))
            drawCircle(Color(0xFF00E5FF), 4.2f * headScale, Offset(center.x + 14.5f * headScale, headY))
        }
        4 -> { // Gold Crown
            val crown = Path().apply {
                moveTo(center.x - 9f * headScale, headY - 12f * headScale)
                lineTo(center.x - 9f * headScale, headY - 21f * headScale)
                lineTo(center.x - 4f * headScale, headY - 16f * headScale)
                lineTo(center.x, headY - 23f * headScale)
                lineTo(center.x + 4f * headScale, headY - 16f * headScale)
                lineTo(center.x + 9f * headScale, headY - 21f * headScale)
                lineTo(center.x + 9f * headScale, headY - 12f * headScale)
                close()
            }
            drawPath(crown, Color(0xFFFACC15))
        }
    }
}
