package com.eventcalendar.wallpaper.renderer;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import com.eventcalendar.wallpaper.logic.ProgressResult;
import com.eventcalendar.wallpaper.model.ShapeType;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The heart of the app: a pure, UI-agnostic drawing engine.
 *
 * It knows nothing about Activities, Views, Contexts or SharedPreferences. Give
 * it a {@link Canvas}, the surface size, a {@link RenderConfig} and a
 * {@link ProgressResult} and it paints one frame. The exact same instance logic
 * backs the in-app preview, the live wallpaper and the shared/exported image.
 *
 * Performance notes:
 *   - All {@link Paint} / {@link RectF} objects are allocated once in the
 *     constructor and reused.
 *   - The per-dot loop allocates nothing.
 *   - Grid layout (columns, cell size, origin) is cached and only recomputed
 *     when an input that affects it actually changes.
 *   - When zoomed/panned the loop culls dots outside the visible viewport.
 */
public final class DotCalendarRenderer {

    private final Paint livedPaint;
    private final Paint remainingPaint;
    private final Paint currentPaint;
    private final Paint glowPaint;
    private final Paint primaryTextPaint;
    private final Paint secondaryTextPaint;

    // Reused for square / rounded-square cells - never reallocated in the loop.
    private final RectF cellRect = new RectF();

    // Reused for path-based shapes (diamond / heart / star / cross).
    private final Path shapePath = new Path();

    private static final DateTimeFormatter TIMER_DATE_FMT =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.getDefault());
    private static final DateTimeFormatter TIMER_HM_FMT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());
    private static final DateTimeFormatter TIMER_HMS_FMT =
            DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault());

    // ---- Cached layout (keyed on the inputs below) ----
    private int cWidth = -1;
    private int cHeight = -1;
    private float cDotSize = -1f;
    private float cSpacing = -1f;
    private int cTotal = -1;
    private int cColumnsInput = -1;
    private String cLayout = null;
    private boolean cShowText = false;
    private float cSafeTop = -1f;
    private float cSafeBottom = -1f;
    private float cUserOffsetX = Float.NaN;
    private float cUserOffsetY = Float.NaN;

    private int gColumns;
    private float gCell;       // effective cell size after any fit-shrink
    private float gStride;     // cell + spacing
    private float gStartX;
    private float gStartY;
    private float gTextAreaTop;

    public DotCalendarRenderer() {
        livedPaint = newFillPaint();
        remainingPaint = newFillPaint();
        currentPaint = newFillPaint();

        glowPaint = newFillPaint();

        primaryTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        primaryTextPaint.setTextAlign(Paint.Align.CENTER);
        primaryTextPaint.setFakeBoldText(true);

        secondaryTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        secondaryTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    private static Paint newFillPaint() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        return p;
    }

    /**
     * Draws one full frame onto {@code canvas}. Safe to call repeatedly; does no
     * allocation in the hot path.
     */
    public void render(Canvas canvas, int width, int height,
                       RenderConfig config, ProgressResult result) {
        if (canvas == null || config == null || result == null
                || width <= 0 || height <= 0) {
            return;
        }

        ThemeConfig theme = config.themeConfig;

        // Fills the whole surface and clears the previous frame in one cheap call.
        canvas.drawColor(theme.backgroundColor);

        // Per-frame colour assignment (outside the loop - not per dot).
        livedPaint.setColor(theme.livedColor);
        remainingPaint.setColor(theme.remainingColor);
        remainingPaint.setAlpha(clampAlpha(config.remainingAlpha));
        currentPaint.setColor(theme.currentColor);
        glowPaint.setColor(withAlpha(theme.currentColor, 0x55));

        ensureLayout(width, height, config, result.totalUnits);

        final float half = gCell * 0.5f;
        final float corner = gCell * 0.3f;
        final int total = result.totalUnits;
        final int passed = result.passedUnits;
        final int currentIndex = result.currentUnitIndex;
        final int columns = gColumns;
        final ShapeType shape = config.shapeType;
        final boolean glow = config.showCurrentGlow;

        canvas.save();
        canvas.translate(config.translateX, config.translateY);
        canvas.scale(config.scale, config.scale);

        // Visible content bounds for viewport culling when zoomed/panned.
        final boolean cull = config.scale != 1f
                || config.translateX != 0f || config.translateY != 0f;
        final float visLeft = (-config.translateX) / config.scale;
        final float visTop = (-config.translateY) / config.scale;
        final float visRight = (width - config.translateX) / config.scale;
        final float visBottom = (height - config.translateY) / config.scale;

        for (int i = 0; i < total; i++) {
            int col = i % columns;
            int row = i / columns;

            float left = gStartX + col * gStride;
            float top = gStartY + row * gStride;
            float cx = left + half;
            float cy = top + half;

            if (cull) {
                if (cx + half < visLeft || cx - half > visRight
                        || cy + half < visTop || cy - half > visBottom) {
                    continue;
                }
            }

            Paint paint = (i < passed) ? livedPaint : remainingPaint;
            boolean isCurrent = (i == currentIndex);
            if (isCurrent) {
                paint = currentPaint;
                if (glow) {
                    canvas.drawCircle(cx, cy, half * 1.9f, glowPaint);
                }
            }

            switch (shape) {
                case SQUARE:
                    cellRect.set(left, top, left + gCell, top + gCell);
                    canvas.drawRect(cellRect, paint);
                    break;
                case ROUNDED_SQUARE:
                    cellRect.set(left, top, left + gCell, top + gCell);
                    canvas.drawRoundRect(cellRect, corner, corner, paint);
                    break;
                case DIAMOND:
                    drawDiamond(canvas, cx, cy, half, paint);
                    break;
                case HEART:
                    drawHeart(canvas, cx, cy, half, paint);
                    break;
                case STAR:
                    drawStar(canvas, cx, cy, half, paint);
                    break;
                case CROSS:
                    drawCross(canvas, cx, cy, half, paint);
                    break;
                case DOT:
                default:
                    canvas.drawCircle(cx, cy, half, paint);
                    break;
            }
        }

        canvas.restore();

        // Text shows in every layout except fullscreen (which is edge-to-edge
        // grid). The grid above reserved room for it in ensureLayout().
        if (config.showText && !RenderConfig.LAYOUT_FULLSCREEN.equals(config.layoutMode)) {
            drawText(canvas, width, theme, config, result);
        }

        if (config.showTimer) {
            drawTimer(canvas, width, height, theme, config);
        }
    }

    /**
     * Draws the live clock/timer overlay. The current time is read here so the
     * in-app preview animates on each invalidate(); the static wallpaper simply
     * snapshots the moment it last rendered.
     */
    private void drawTimer(Canvas canvas, int width, int height,
                           ThemeConfig theme, RenderConfig config) {
        LocalDateTime now = LocalDateTime.now();
        String dateLine = null;
        String timeLine = null;

        switch (config.timerLevel) {
            case 1:
                dateLine = TIMER_DATE_FMT.format(now);
                break;
            case 2:
                timeLine = TIMER_HM_FMT.format(now);
                break;
            case 3:
                timeLine = TIMER_HMS_FMT.format(now);
                break;
            case 4:
                timeLine = TIMER_HMS_FMT.format(now) + ":"
                        + String.format(Locale.US, "%02d", now.getNano() / 10_000_000);
                break;
            case 5:
            default:
                dateLine = TIMER_DATE_FMT.format(now);
                timeLine = TIMER_HMS_FMT.format(now) + ":"
                        + String.format(Locale.US, "%03d", now.getNano() / 1_000_000);
                break;
        }

        float timeSize = width * 0.085f;
        float dateSize = width * 0.045f;
        float cx = width * 0.5f + config.timerOffsetX * width;
        float y = height * 0.15f + config.timerOffsetY * height;

        if (dateLine != null) {
            secondaryTextPaint.setColor(theme.secondaryTextColor);
            secondaryTextPaint.setTextSize(dateSize);
            canvas.drawText(dateLine, cx, y, secondaryTextPaint);
            y += dateSize * 1.6f;
        }
        if (timeLine != null) {
            primaryTextPaint.setColor(theme.textColor);
            primaryTextPaint.setTextSize(timeSize);
            canvas.drawText(timeLine, cx, y, primaryTextPaint);
        }
    }

    private void drawText(Canvas canvas, int width, ThemeConfig theme,
                          RenderConfig config, ProgressResult result) {
        float primarySize = width * 0.06f;
        float secondarySize = width * 0.04f;
        primaryTextPaint.setColor(theme.textColor);
        primaryTextPaint.setTextSize(primarySize);
        secondaryTextPaint.setColor(theme.secondaryTextColor);
        secondaryTextPaint.setTextSize(secondarySize);

        float cx = width * 0.5f;
        float y = gTextAreaTop + primarySize;
        float lineGap = secondarySize * 1.5f;

        if (config.showPercentage) {
            String pct = String.format(java.util.Locale.getDefault(),
                    "%.2f%% completed", result.progressPercentage);
            canvas.drawText(pct, cx, y, primaryTextPaint);
            y += primarySize + lineGap;
        } else {
            canvas.drawText(result.progressText, cx, y, primaryTextPaint);
            y += primarySize + lineGap;
        }

        canvas.drawText(result.progressText, cx, y, secondaryTextPaint);
        y += lineGap + secondarySize;

        if (config.showRemaining) {
            canvas.drawText(result.remainingText, cx, y, secondaryTextPaint);
            y += lineGap + secondarySize;
        }

        if (config.showMotivational && config.motivationalText != null
                && !config.motivationalText.isEmpty()) {
            canvas.drawText(config.motivationalText, cx, y, secondaryTextPaint);
        }
    }

    /**
     * Recomputes the grid geometry only when an input that affects it changed.
     * Zoom / pan ({@code scale}, {@code translate}) deliberately do NOT
     * invalidate the cache.
     */
    private void ensureLayout(int width, int height, RenderConfig config, int total) {
        boolean unchanged = width == cWidth
                && height == cHeight
                && config.dotSize == cDotSize
                && config.dotSpacing == cSpacing
                && total == cTotal
                && config.columns == cColumnsInput
                && config.showText == cShowText
                && config.safeTopOffset == cSafeTop
                && config.safeBottomOffset == cSafeBottom
                && config.userOffsetX == cUserOffsetX
                && config.userOffsetY == cUserOffsetY
                && equalsLayout(cLayout, config.layoutMode);
        if (unchanged) {
            return;
        }

        cWidth = width;
        cHeight = height;
        cDotSize = config.dotSize;
        cSpacing = config.dotSpacing;
        cTotal = total;
        cColumnsInput = config.columns;
        cShowText = config.showText;
        cSafeTop = config.safeTopOffset;
        cSafeBottom = config.safeBottomOffset;
        cUserOffsetX = config.userOffsetX;
        cUserOffsetY = config.userOffsetY;
        cLayout = config.layoutMode;

        float sidePad = width * 0.05f;
        float availLeft = sidePad;
        float availWidth = width - sidePad * 2f;

        float topPad = width * 0.05f + config.safeTopOffset;
        float bottomPad = width * 0.05f + config.safeBottomOffset;

        // Reserve a bottom text band for any layout that shows text except
        // fullscreen. Both center and bottom_text get the band.
        boolean bottomText = config.showText
                && !RenderConfig.LAYOUT_FULLSCREEN.equals(config.layoutMode);
        float textAreaHeight = bottomText ? height * 0.18f : 0f;

        float availTop = topPad;
        float availHeight = height - topPad - bottomPad - textAreaHeight;
        if (availHeight < 1f) {
            availHeight = height - topPad - bottomPad;
            textAreaHeight = 0f;
        }

        float dot = config.dotSize;
        float spacing = config.dotSpacing;
        float stride = dot + spacing;

        int columns = config.columns > 0
                ? config.columns
                : Math.max(1, (int) Math.floor((availWidth + spacing) / stride));

        int rows = (int) Math.ceil((double) total / (double) columns);
        if (rows < 1) {
            rows = 1;
        }

        float gridWidth = columns * stride - spacing;
        float gridHeight = rows * stride - spacing;

        // Fit-to-screen: shrink the cell uniformly if the grid is too tall.
        if (gridHeight > availHeight) {
            float f = availHeight / gridHeight;
            dot *= f;
            spacing *= f;
            stride *= f;
            gridWidth *= f;
            gridHeight *= f;
        }
        // Also guard horizontal overflow (e.g. forced column count).
        if (gridWidth > availWidth) {
            float f = availWidth / gridWidth;
            dot *= f;
            spacing *= f;
            stride *= f;
            gridWidth *= f;
            gridHeight *= f;
        }

        gColumns = columns;
        gCell = dot;
        gStride = stride;

        // Horizontal: always centre within the available band.
        gStartX = availLeft + (availWidth - gridWidth) * 0.5f;

        // Vertical: depends on layout mode.
        if (RenderConfig.LAYOUT_FULLSCREEN.equals(config.layoutMode)) {
            gStartY = availTop;
        } else {
            // center & bottom_text both centre within their available height
            gStartY = availTop + (availHeight - gridHeight) * 0.5f;
        }

        // Apply the persisted user drag offset (stored as a fraction of the
        // surface size) so it maps identically on the small preview and the
        // full-screen wallpaper.
        gStartX += config.userOffsetX * width;
        gStartY += config.userOffsetY * height;

        gTextAreaTop = availTop + availHeight + (bottomText ? height * 0.02f : 0f);
    }

    private void drawDiamond(Canvas canvas, float cx, float cy, float r, Paint paint) {
        shapePath.reset();
        shapePath.moveTo(cx, cy - r);
        shapePath.lineTo(cx + r, cy);
        shapePath.lineTo(cx, cy + r);
        shapePath.lineTo(cx - r, cy);
        shapePath.close();
        canvas.drawPath(shapePath, paint);
    }

    private void drawHeart(Canvas canvas, float cx, float cy, float r, Paint paint) {
        shapePath.reset();
        float top = cy - r * 0.5f;
        shapePath.moveTo(cx, cy + r * 0.85f);
        shapePath.cubicTo(cx - r * 1.4f, cy - r * 0.2f,
                cx - r * 0.6f, cy - r * 1.2f, cx, top);
        shapePath.cubicTo(cx + r * 0.6f, cy - r * 1.2f,
                cx + r * 1.4f, cy - r * 0.2f, cx, cy + r * 0.85f);
        shapePath.close();
        canvas.drawPath(shapePath, paint);
    }

    private void drawStar(Canvas canvas, float cx, float cy, float r, Paint paint) {
        shapePath.reset();
        float inner = r * 0.45f;
        for (int p = 0; p < 10; p++) {
            float radius = (p % 2 == 0) ? r : inner;
            double a = Math.toRadians(-90 + p * 36);
            float px = cx + (float) Math.cos(a) * radius;
            float py = cy + (float) Math.sin(a) * radius;
            if (p == 0) {
                shapePath.moveTo(px, py);
            } else {
                shapePath.lineTo(px, py);
            }
        }
        shapePath.close();
        canvas.drawPath(shapePath, paint);
    }

    private void drawCross(Canvas canvas, float cx, float cy, float r, Paint paint) {
        float arm = r * 0.38f;
        canvas.drawRect(cx - arm, cy - r, cx + arm, cy + r, paint);
        canvas.drawRect(cx - r, cy - arm, cx + r, cy + arm, paint);
    }

    private static boolean equalsLayout(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static int clampAlpha(int alpha) {
        if (alpha < 0) return 0;
        if (alpha > 255) return 255;
        return alpha;
    }
}
