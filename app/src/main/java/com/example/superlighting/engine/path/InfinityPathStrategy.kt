package com.example.superlighting.engine.path

import android.graphics.Path
import android.graphics.RectF
import com.example.superlighting.engine.EdgeLightingConfig
import kotlin.math.max
import kotlin.math.min

/**
 * Strategy vẽ đường viền dạng Infinity (U / V).
 *
 * Infinity U: Khắc một khe hình chữ U ở giữa cạnh trên.
 *   - infinityWidth: chiều rộng khe (min = 2 holes chập, max = full screen)
 *   - infinityHeight: chiều sâu khe (min = 2 holes chập)
 *   - infinityRadiusTop: bo góc ở 2 vai trên của khe (0 = vuông, max ~60°)
 *
 * Infinity V: Khắc một khe hình chữ V ở giữa cạnh trên.
 *   - infinityWidth: chiều rộng miệng V (max = 1/3 screen)
 *   - infinityHeight: chiều sâu V (max full, min = bằng border width)
 *   - infinityRadiusTop: bo góc ở 2 vai trên
 *   - infinityRadiusBottom: bo góc ở đáy V (0 = nhọn, max = bo tròn thành U)
 */
class InfinityPathStrategy : BorderPathProvider {

    override fun buildPath(params: BorderShapeParams): Path {
        return if (params.infinityShape == EdgeLightingConfig.INFINITY_SHAPE_V) {
            buildInfinityV(params)
        } else {
            buildInfinityU(params)
        }
    }

    /**
     * Infinity U: Khe hình chữ U bo tròn ở đáy.
     * Hình dạng: vai trái → thành trái xuống → đáy bo tròn → thành phải lên → vai phải
     */
    private fun buildInfinityU(params: BorderShapeParams): Path {
        val path = Path()
        val rect = params.borderRect
        val tlR = params.topLeftRadius
        val trR = params.topRightRadius
        val brR = params.bottomRightRadius
        val blR = params.bottomLeftRadius

        val top = rect.top
        val bottom = rect.bottom
        val left = rect.left
        val right = rect.right
        val cx = rect.centerX()

        val halfW = params.infinityWidthPx / 2f
        val depth = params.infinityHeightPx
        val rTop = params.infinityRadiusTopPx.coerceIn(0f, min(halfW, depth))

        // Clamp corner radii so they don't overlap with the infinity cutout
        val maxLeftCorner = (cx - halfW - left).coerceAtLeast(0f)
        val maxRightCorner = (right - cx - halfW).coerceAtLeast(0f)
        val safeTlR = tlR.coerceAtMost(maxLeftCorner)
        val safeTrR = trR.coerceAtMost(maxRightCorner)

        // Bo tròn đáy U: bán kính = min(halfW, depth/2) để luôn vừa
        val bottomRadius = min(halfW, depth / 2f).coerceAtLeast(0f)

        val uLeft = cx - halfW
        val uRight = cx + halfW
        val uBottom = top + depth

        path.moveTo(left + safeTlR, top)

        // --- Vai trái của khe ---
        path.lineTo(uLeft - rTop, top)
        if (rTop > 0f) {
            // Bo góc vai trái: cong từ ngang sang xuống
            path.quadTo(uLeft, top, uLeft, top + rTop)
        }

        // Thành trái xuống đến gần đáy
        path.lineTo(uLeft, uBottom - bottomRadius)

        // Đáy U bo tròn
        if (bottomRadius > 0f) {
            path.arcTo(
                RectF(uLeft, uBottom - bottomRadius * 2, uLeft + bottomRadius * 2, uBottom),
                180f, -90f, false
            )
            path.arcTo(
                RectF(uRight - bottomRadius * 2, uBottom - bottomRadius * 2, uRight, uBottom),
                90f, -90f, false
            )
        } else {
            path.lineTo(uLeft, uBottom)
            path.lineTo(uRight, uBottom)
        }

        // Thành phải lên
        path.lineTo(uRight, top + rTop)
        if (rTop > 0f) {
            // Bo góc vai phải: cong từ lên sang ngang
            path.quadTo(uRight, top, uRight + rTop, top)
        }

        // --- Tiếp tục viền phải ---
        path.lineTo(right - safeTrR, top)
        drawCorner(path, right - safeTrR * 2, top, right, top + safeTrR * 2, 270f, 90f, safeTrR)

        path.lineTo(right, bottom - brR)
        drawCorner(path, right - brR * 2, bottom - brR * 2, right, bottom, 0f, 90f, brR)

        path.lineTo(left + blR, bottom)
        drawCorner(path, left, bottom - blR * 2, left + blR * 2, bottom, 90f, 90f, blR)

        path.lineTo(left, top + safeTlR)
        drawCorner(path, left, top, left + safeTlR * 2, top + safeTlR * 2, 180f, 90f, safeTlR)

        path.close()
        return path
    }

    /**
     * Infinity V: Khe hình chữ V nhọn (hoặc bo tròn ở đáy tùy infinityRadiusBottom).
     * Hình dạng: vai trái → đường chéo xuống → đáy (nhọn hoặc cong) → đường chéo lên → vai phải
     */
    private fun buildInfinityV(params: BorderShapeParams): Path {
        val path = Path()
        val rect = params.borderRect
        val tlR = params.topLeftRadius
        val trR = params.topRightRadius
        val brR = params.bottomRightRadius
        val blR = params.bottomLeftRadius

        val top = rect.top
        val bottom = rect.bottom
        val left = rect.left
        val right = rect.right
        val cx = rect.centerX()

        val halfW = params.infinityWidthPx / 2f
        val depth = params.infinityHeightPx
        val rTop = params.infinityRadiusTopPx.coerceIn(0f, min(halfW, depth))
        val rBottom = params.infinityRadiusBottomPx.coerceIn(0f, min(halfW, depth / 2f))

        // Clamp corner radii
        val maxLeftCorner = (cx - halfW - left).coerceAtLeast(0f)
        val maxRightCorner = (right - cx - halfW).coerceAtLeast(0f)
        val safeTlR = tlR.coerceAtMost(maxLeftCorner)
        val safeTrR = trR.coerceAtMost(maxRightCorner)

        val vLeft = cx - halfW
        val vRight = cx + halfW
        val vBottom = top + depth

        path.moveTo(left + safeTlR, top)

        // --- V-Shape Bằng Cubic Bezier ---
        // Người dùng muốn:
        // 1. Khi rTop=0, rBottom=0: Cạnh là đường thẳng tắp (V nhọn hoàn toàn).
        // 2. Khi tăng rTop/rBottom: Toàn bộ cạnh V sẽ cong mượt như giọt nước, thay vì chỉ cong ở các góc nối.
        
        val t = max(rTop / halfW.coerceAtLeast(1f), rBottom / (depth/2f).coerceAtLeast(1f)).coerceIn(0f, 1f)
        
        val P0_x = vLeft - rTop
        val P0_y = top
        
        val P3_x = cx
        val P3_y = vBottom // Cạnh trái luôn hội tụ chính xác tại gốc khuyết
        
        path.lineTo(P0_x, P0_y) // Đi tới điểm bắt đầu của vai trái
        
        // Curve Trái
        // P1 đảm bảo tangent ngang ở viền trên để C1-continuous
        val P1_x = vLeft
        val P1_y = top
        
        // P2 kiểm soát bụng của đường cong.
        // Khi t=0 (V thẳng), P2 phải nằm trên đoạn thẳng nối vLeft và tâm V.
        val straightP2X = vLeft + (P3_x - vLeft) * 0.6f
        val straightP2Y = top + (P3_y - top) * 0.6f
        
        // Khi t>0 (tạo độ bầu), P2 dịch chuyển về phía góc (vLeft, vBottom)
        val curvedP2X = vLeft
        val curvedP2Y = vBottom 
        
        val P2_x = straightP2X + (curvedP2X - straightP2X) * t
        val P2_y = straightP2Y + (curvedP2Y - straightP2Y) * t
        
        path.cubicTo(P1_x, P1_y, P2_x, P2_y, P3_x, P3_y)
        
        // Curve Phải (Đối xứng của Left)
        val P4_x = cx      // Điểm bắt đầu của cạnh phải
        val P4_y = vBottom
        
        val P5_x = vRight
        val P5_y = top
        
        // P6 đối xứng với P2
        val straightP6X = vRight - (vRight - P4_x) * 0.6f
        val straightP6Y = top + (P4_y - top) * 0.6f
        
        val curvedP6X = vRight
        val curvedP6Y = vBottom
        
        val P6_x = straightP6X + (curvedP6X - straightP6X) * t
        val P6_y = straightP6Y + (curvedP6Y - straightP6Y) * t
        
        val P7_x = vRight + rTop
        val P7_y = top
        
        path.cubicTo(P6_x, P6_y, P5_x, P5_y, P7_x, P7_y)

        // --- Tiếp tục viền ---
        path.lineTo(right - safeTrR, top)
        drawCorner(path, right - safeTrR * 2, top, right, top + safeTrR * 2, 270f, 90f, safeTrR)

        path.lineTo(right, bottom - brR)
        drawCorner(path, right - brR * 2, bottom - brR * 2, right, bottom, 0f, 90f, brR)

        path.lineTo(left + blR, bottom)
        drawCorner(path, left, bottom - blR * 2, left + blR * 2, bottom, 90f, 90f, blR)

        path.lineTo(left, top + safeTlR)
        drawCorner(path, left, top, left + safeTlR * 2, top + safeTlR * 2, 180f, 90f, safeTlR)

        path.close()
        return path
    }

    /** Helper: vẽ arc nếu radius > 0, nếu không thì lineTo góc. */
    private fun drawCorner(
        path: Path,
        rectLeft: Float, rectTop: Float,
        rectRight: Float, rectBottom: Float,
        startAngle: Float, sweepAngle: Float,
        radius: Float
    ) {
        if (radius > 0f) {
            path.arcTo(RectF(rectLeft, rectTop, rectRight, rectBottom), startAngle, sweepAngle, false)
        }
    }
}
