package moe.susil.sonora.ui.launch

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import kotlin.math.PI
import kotlin.math.sin
import moe.susil.sonora.R
import moe.susil.sonora.data.settings.AppSettings

/** Animates the launch logo over the app's first frame. */
internal object SonoraLaunchSplash {
    private const val DURATION_MS = 400L
    private const val FADE_START = 0.80f
    private const val LEGACY_LOGO_DP = 184f

    // MainActivity's warm starts, theme changes, and rotations share this process.
    private var activityCreated = false

    fun install(activity: ComponentActivity, restoring: Boolean) {
        if (activityCreated) return
        activityCreated = true
        if (restoring || activity.intent?.action?.let { it != Intent.ACTION_MAIN } == true ||
            AppSettings.reduceAnimation.value || !ValueAnimator.areAnimatorsEnabled()
        ) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            installSystemExit(activity)
        } else {
            installLegacyOverlay(activity)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun installSystemExit(activity: ComponentActivity) {
        activity.splashScreen.setOnExitAnimationListener { splash ->
            val icon = splash.iconView
            val logo = loadLogo(activity)
            if (icon == null || logo == null || !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                splash.remove()
                return@setOnExitAnimationListener
            }
            val splashPosition = IntArray(2).also(splash::getLocationInWindow)
            val iconPosition = IntArray(2).also(icon::getLocationInWindow)
            val density = activity.resources.displayMetrics.density
            val measured = minOf(icon.width, icon.height).toFloat()
            val ripple = GlassLogoView(activity, logo).apply {
                if (measured > 0f) {
                    anchorX = (iconPosition[0] - splashPosition[0]) + icon.width / 2f
                    anchorY = (iconPosition[1] - splashPosition[1]) + icon.height / 2f
                    // Matches the inset in the system launch icon drawable.
                    logoSide = (measured - 104f * density).takeIf { it > 0f }
                }
            }
            splash.addView(ripple, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            icon.alpha = 0f
            animate(activity, ripple, splash, splash::remove)
        }
    }

    private fun installLegacyOverlay(activity: ComponentActivity) {
        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        // Let setContent attach the UI before adding the launch overlay.
        content.post {
            if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return@post
            val logo = loadLogo(activity) ?: return@post
            val ripple = GlassLogoView(activity, logo).apply { setBackgroundColor(Color.BLACK) }
            content.addView(ripple, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            animate(activity, ripple, ripple) { content.removeView(ripple) }
        }
    }

    private fun loadLogo(context: Context): Bitmap? =
        BitmapFactory.decodeResource(context.resources, R.drawable.ic_sonora_logo)

    private fun animate(activity: ComponentActivity, ripple: GlassLogoView, surface: View, remove: () -> Unit) {
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = DURATION_MS
            interpolator = LinearInterpolator()
            addUpdateListener {
                val position = it.animatedFraction
                ripple.progress = position
                surface.alpha = 1f - ((position - FADE_START) / (1f - FADE_START)).coerceIn(0f, 1f)
            }
        }
        val observer = object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { animator.cancel() }
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                activity.lifecycle.removeObserver(observer)
                remove()
            }
        })
        activity.lifecycle.addObserver(observer)
        animator.start()
    }

    private class GlassLogoView(context: Context, private val logo: Bitmap) : View(context) {
        var anchorX: Float? = null
        var anchorY: Float? = null
        var logoSide: Float? = null
        var progress = 0f
            set(value) {
                field = value
                invalidate()
            }

        private val logoBounds = RectF(0f, 0f, logo.width.toFloat(), logo.height.toFloat())
        private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val highlight = Path()
        private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        }
        private val shader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { LogoRefraction(logo) }.getOrNull()
        } else null

        init {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (width == 0 || height == 0) return
            val side = (logoSide ?: (LEGACY_LOGO_DP * resources.displayMetrics.density))
                .coerceAtMost(minOf(width, height).toFloat())
            val fit = side / maxOf(logo.width, logo.height)
            val x = (anchorX ?: width / 2f) - logo.width * fit / 2f
            val y = (anchorY ?: height / 2f) - logo.height * fit / 2f
            val saved = canvas.save()
            canvas.translate(x, y)
            canvas.scale(fit, fit)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null && canvas.isHardwareAccelerated) {
                shader.draw(canvas, logoBounds, progress)
            } else {
                drawGlassHighlight(canvas)
            }
            canvas.restoreToCount(saved)
        }

        private fun drawGlassHighlight(canvas: Canvas) {
            val saved = canvas.saveLayer(logoBounds, null)
            canvas.drawBitmap(logo, null, logoBounds, logoPaint)
            highlight.rewind()
            val ripple = -0.13f + 1.29f * progress
            for (step in 0..32) {
                val x = step / 32f
                val y = ripple - 0.13f * x - 0.063f * sin((x * 1.25f + ripple * 0.55f) * 2f * PI.toFloat())
                if (step == 0) highlight.moveTo(0f, y * logo.height)
                else highlight.lineTo(x * logo.width, y * logo.height)
            }
            highlightPaint.color = 0x30FFD4DD
            highlightPaint.strokeWidth = logo.height * 0.086f
            canvas.drawPath(highlight, highlightPaint)
            highlightPaint.color = 0x83FFF5F6.toInt()
            highlightPaint.strokeWidth = logo.height * 0.009f
            canvas.drawPath(highlight, highlightPaint)
            canvas.restoreToCount(saved)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class LogoRefraction(logo: Bitmap) {
    private val shader = RuntimeShader(GLASS_RIPPLE).apply {
        val image = BitmapShader(logo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        setInputShader("logo", image)
        setFloatUniform("bounds", logo.width.toFloat(), logo.height.toFloat())
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = this@LogoRefraction.shader }

    fun draw(canvas: Canvas, bounds: RectF, progress: Float) {
        shader.setFloatUniform("progress", progress)
        canvas.drawRect(bounds, paint)
    }
}

private const val GLASS_RIPPLE = """
    uniform shader logo;
    uniform float2 bounds;
    uniform float progress;

    float ridge(float delta, float center, float width) {
        float distance = (delta - center) / width;
        return exp(-distance * distance);
    }

    half4 main(float2 xy) {
        half4 original = logo.eval(xy);
        if (original.a <= 0.001) return original;

        float2 point = xy / bounds;
        float angle = (point.x * 1.25 + point.y * 0.55) * 6.283185;
        float wave = point.y + point.x * 0.13 + 0.063 * sin(angle);
        float delta = wave - mix(-0.13, 1.16, progress);
        float lens = ridge(delta, 0.0, 0.084);
        float refraction = lens * sin(delta * 27.0);
        float2 bentPoint = clamp(xy + float2(cos(angle) * refraction * 0.034, refraction * 0.062) * bounds,
            float2(0.5), bounds - float2(0.5));
        half4 bent = logo.eval(bentPoint);

        // Preserve the artwork's alpha so the refraction stays inside the mark.
        float coverage = float(original.a);
        float3 bentColor = float3(bent.rgb) * (coverage / max(float(bent.a), 0.001));
        float3 color = mix(float3(original.rgb), bentColor, lens * 0.73 * smoothstep(0.04, 0.55, float(bent.a)));
        color *= 1.0 - 0.10 * ridge(delta, 0.040, 0.018);
        float sharp = ridge(delta, -0.013, 0.008);
        float soft = ridge(delta, -0.034, 0.026);
        float trailing = ridge(delta, 0.031, 0.006);
        float reflection = (0.43 * sharp + 0.20 * soft + 0.17 * trailing) * (0.72 + 0.28 * cos(angle));
        color = mix(color, float3(1.0, 0.88, 0.91) * coverage, reflection);
        return half4(half3(clamp(color, float3(0.0), float3(coverage))), original.a);
    }
"""
