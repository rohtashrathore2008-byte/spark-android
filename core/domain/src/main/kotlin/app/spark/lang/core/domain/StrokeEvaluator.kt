package app.spark.lang.core.domain

import kotlin.math.hypot

data class Pt(val x: Float, val y: Float)

data class StrokeCheck(
    val accepted: Boolean,
    val hint: String,
)

object StrokeEvaluator {
    private val svgTokenRegex = Regex("[MmLlHhVvCcSsQqZz]|[-+]?(?:\\d+\\.\\d+|\\d+\\.?|\\.\\d+)")

    fun sampleSvgPath(d: String, stepsPerCurve: Int = 10): List<Pt> {
        val tokens = svgTokenRegex.findAll(d).map { it.value }.toList()
        if (tokens.isEmpty()) return emptyList()

        val out = ArrayList<Pt>(32)
        var i = 0
        var cmd = '\u0000'
        var prevCmd = '\u0000'
        var curX = 0f
        var curY = 0f
        var startX = 0f
        var startY = 0f
        var lastCtrlX = 0f
        var lastCtrlY = 0f

        fun hasNumber(): Boolean = i < tokens.size && tokens[i].first().let {
            it.isDigit() || it == '-' || it == '+' || it == '.'
        }

        fun nextFloat(): Float {
            val v = tokens[i].toFloatOrNull() ?: 0f
            i++
            return v
        }

        while (i < tokens.size) {
            val tok = tokens[i]
            if (tok.length == 1 && tok[0].isLetter()) {
                cmd = tok[0]
                i++
                if (cmd == 'Z' || cmd == 'z') {
                    out.add(Pt(startX, startY))
                    curX = startX
                    curY = startY
                    prevCmd = cmd
                    continue
                }
            } else if (cmd == '\u0000') {
                i++
                continue
            } else if (cmd == 'M') {
                cmd = 'L'
            } else if (cmd == 'm') {
                cmd = 'l'
            }

            if (!hasNumber()) continue

            when (cmd) {
                'M', 'm' -> {
                    val nx = nextFloat() + if (cmd == 'm') curX else 0f
                    val ny = nextFloat() + if (cmd == 'm') curY else 0f
                    curX = nx
                    curY = ny
                    startX = nx
                    startY = ny
                    out.add(Pt(nx, ny))
                    prevCmd = cmd
                    cmd = if (cmd == 'M') 'L' else 'l'
                }
                'L', 'l' -> {
                    val nx = nextFloat() + if (cmd == 'l') curX else 0f
                    val ny = nextFloat() + if (cmd == 'l') curY else 0f
                    out.add(Pt(nx, ny))
                    curX = nx
                    curY = ny
                    prevCmd = cmd
                }
                'H', 'h' -> {
                    val nx = nextFloat() + if (cmd == 'h') curX else 0f
                    out.add(Pt(nx, curY))
                    curX = nx
                    prevCmd = cmd
                }
                'V', 'v' -> {
                    val ny = nextFloat() + if (cmd == 'v') curY else 0f
                    out.add(Pt(curX, ny))
                    curY = ny
                    prevCmd = cmd
                }
                'C', 'c' -> {
                    val rel = cmd == 'c'
                    val x1 = nextFloat() + if (rel) curX else 0f
                    val y1 = nextFloat() + if (rel) curY else 0f
                    val x2 = nextFloat() + if (rel) curX else 0f
                    val y2 = nextFloat() + if (rel) curY else 0f
                    val x3 = nextFloat() + if (rel) curX else 0f
                    val y3 = nextFloat() + if (rel) curY else 0f
                    for (step in 1..stepsPerCurve) {
                        val t = step.toFloat() / stepsPerCurve.toFloat()
                        out.add(cubicBezier(curX, curY, x1, y1, x2, y2, x3, y3, t))
                    }
                    lastCtrlX = x2
                    lastCtrlY = y2
                    curX = x3
                    curY = y3
                    prevCmd = cmd
                }
                'S', 's' -> {
                    val rel = cmd == 's'
                    val hasCubicCtrl = prevCmd == 'C' || prevCmd == 'c' || prevCmd == 'S' || prevCmd == 's'
                    val x1 = if (hasCubicCtrl) 2f * curX - lastCtrlX else curX
                    val y1 = if (hasCubicCtrl) 2f * curY - lastCtrlY else curY
                    val x2 = nextFloat() + if (rel) curX else 0f
                    val y2 = nextFloat() + if (rel) curY else 0f
                    val x3 = nextFloat() + if (rel) curX else 0f
                    val y3 = nextFloat() + if (rel) curY else 0f
                    for (step in 1..stepsPerCurve) {
                        val t = step.toFloat() / stepsPerCurve.toFloat()
                        out.add(cubicBezier(curX, curY, x1, y1, x2, y2, x3, y3, t))
                    }
                    lastCtrlX = x2
                    lastCtrlY = y2
                    curX = x3
                    curY = y3
                    prevCmd = cmd
                }
                'Q', 'q' -> {
                    val rel = cmd == 'q'
                    val x1 = nextFloat() + if (rel) curX else 0f
                    val y1 = nextFloat() + if (rel) curY else 0f
                    val x2 = nextFloat() + if (rel) curX else 0f
                    val y2 = nextFloat() + if (rel) curY else 0f
                    for (step in 1..stepsPerCurve) {
                        val t = step.toFloat() / stepsPerCurve.toFloat()
                        val u = 1f - t
                        out.add(
                            Pt(
                                u * u * curX + 2f * u * t * x1 + t * t * x2,
                                u * u * curY + 2f * u * t * y1 + t * t * y2,
                            )
                        )
                    }
                    lastCtrlX = x1
                    lastCtrlY = y1
                    curX = x2
                    curY = y2
                    prevCmd = cmd
                }
                else -> i++
            }
        }
        return out
    }

    private fun cubicBezier(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        t: Float,
    ): Pt {
        val u = 1f - t
        val u2 = u * u
        val t2 = t * t
        return Pt(
            u2 * u * x0 + 3f * u2 * t * x1 + 3f * u * t2 * x2 + t2 * t * x3,
            u2 * u * y0 + 3f * u2 * t * y1 + 3f * u * t2 * y2 + t2 * t * y3,
        )
    }

    fun polylineLength(pts: List<Pt>): Float {
        if (pts.size < 2) return 0f
        var sum = 0f
        for (idx in 1 until pts.size) {
            sum += dist(pts[idx - 1], pts[idx])
        }
        return sum
    }

    fun resamplePolyline(pts: List<Pt>, n: Int = 24): List<Pt> {
        if (pts.isEmpty() || n <= 0) return emptyList()
        if (pts.size == 1) return List(n) { pts[0] }
        val total = polylineLength(pts)
        if (total < 0.001f) return List(n) { pts[0] }
        val step = total / (n - 1).coerceAtLeast(1)
        val out = ArrayList<Pt>(n)
        out.add(pts.first())
        var accumulated = 0f
        var prev = pts.first()
        var idx = 1
        while (idx < pts.size) {
            val cur = pts[idx]
            val seg = dist(prev, cur)
            if (accumulated + seg >= step && out.size < n) {
                val ratio = ((step - accumulated) / seg.coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
                val np = Pt(prev.x + ratio * (cur.x - prev.x), prev.y + ratio * (cur.y - prev.y))
                out.add(np)
                prev = np
                accumulated = 0f
            } else {
                accumulated += seg
                prev = cur
                idx++
            }
        }
        while (out.size < n) out.add(pts.last())
        return out
    }

    fun evaluateStroke(userPtsIn109: List<Pt>, targetSvgD: String): StrokeCheck {
        val targetRaw = sampleSvgPath(targetSvgD)
        if (targetRaw.isEmpty()) return StrokeCheck(true, "Stroke recorded")
        val targetLen = polylineLength(targetRaw)
        val userLen = polylineLength(userPtsIn109)
        if (userPtsIn109.size < 2 || (targetLen >= 12f && userLen < 5f)) {
            return StrokeCheck(false, "Draw a longer stroke starting near ①")
        }

        val u = resamplePolyline(userPtsIn109, 24)
        val t = resamplePolyline(targetRaw, 24)

        val tx = t.last().x - t.first().x
        val ty = t.last().y - t.first().y
        val tVec = hypot(tx, ty)
        val ux = u.last().x - u.first().x
        val uy = u.last().y - u.first().y
        val uVec = hypot(ux, uy)
        if (tVec >= 14f) {
            val cos = if (uVec < 1f) -1f else (ux * tx + uy * ty) / (uVec * tVec)
            if (cos < 0.18f) {
                return StrokeCheck(false, "Draw in the stroke direction starting at ①")
            }
        }

        val startDist = dist(u.first(), t.first())
        if (startDist > 32f) {
            return StrokeCheck(false, "Start closer to the ① dot")
        }

        val endDist = dist(u.last(), t.last())
        if (endDist > 34f) {
            return StrokeCheck(false, "Follow the stroke path to the end")
        }

        val meanDist = (0 until 24).map { dist(u[it], t[it]) }.average()
        if (meanDist > 25.0) {
            return StrokeCheck(false, "Follow the stroke shape more closely")
        }
        return StrokeCheck(true, "Clean stroke")
    }

    private fun dist(a: Pt, b: Pt): Float = hypot(a.x - b.x, a.y - b.y)
}
