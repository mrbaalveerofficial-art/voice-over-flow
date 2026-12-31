package com.socialwhisper.voiceoverflow;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * Crisp 24x24 geometric vector icons (uniform rounded stroke, Lucide/SF-style).
 * Eliminates colorful cartoon emojis across UI chrome so every screen feels cohesive and premium.
 */
public final class Icons {
    private Icons() {}

    public static Drawable get(Context c, String name, int color, int sizeDp) {
        float d = c.getResources().getDisplayMetrics().density;
        return new VectorDrawable(name == null ? "" : name, color, Math.round(sizeDp * d));
    }

    public static ImageView view(Context c, String name, int color, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(get(c, name, color, sizeDp));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return iv;
    }

    /** Sleek rounded-square tinted badge containing a centered vector icon. */
    public static View badge(Context c, String name, int iconColor, int bgColor, int boxDp, int iconDp) {
        float d = c.getResources().getDisplayMetrics().density;
        int boxPx = Math.round(boxDp * d);
        FrameLayout f = new FrameLayout(c);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bgColor);
        g.setCornerRadius(Math.round(boxDp * 0.30f * d));
        g.setStroke(Math.max(1, Math.round(d)), Color.argb(45,
                Color.red(iconColor), Color.green(iconColor), Color.blue(iconColor)));
        f.setBackground(g);
        f.setSoundEffectsEnabled(false);
        ImageView iv = view(c, name, iconColor, iconDp);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                Math.round(iconDp * d), Math.round(iconDp * d));
        lp.gravity = Gravity.CENTER;
        f.addView(iv, lp);
        f.setLayoutParams(new FrameLayout.LayoutParams(boxPx, boxPx));
        return f;
    }

    /** Filled rounded-square brand tile (Facebook, YouTube, Instagram) matching modern social footer style. */
    public static View socialTile(Context c, String brand, String contentDesc, int boxDp) {
        float d = c.getResources().getDisplayMetrics().density;
        int boxPx = Math.round(boxDp * d);
        FrameLayout f = new FrameLayout(c);
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(boxPx * (10.5f / 48f));
        SocialTileDrawable base = new SocialTileDrawable(brand == null ? "" : brand, boxPx);
        f.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.argb(75, 255, 255, 255)), base, mask));
        f.setClickable(true);
        f.setFocusable(true);
        f.setSoundEffectsEnabled(false);
        f.setContentDescription(contentDesc);
        f.setLayoutParams(new FrameLayout.LayoutParams(boxPx, boxPx));
        return f;
    }

    private static final class SocialTileDrawable extends Drawable {
        private final String brand;
        private final int sizePx;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        SocialTileDrawable(String brand, int sizePx) {
            this.brand = brand;
            this.sizePx = Math.max(1, sizePx);
            bgPaint.setStyle(Paint.Style.FILL);
            fillPaint.setStyle(Paint.Style.FILL);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override public int getIntrinsicWidth() { return sizePx; }
        @Override public int getIntrinsicHeight() { return sizePx; }

        @Override
        public void draw(Canvas c) {
            int w = getBounds().width();
            int h = getBounds().height();
            if (w <= 0 || h <= 0) return;
            float s = Math.min(w, h) / 48f;
            int save = c.save();
            c.translate((w - 48f * s) * 0.5f, (h - 48f * s) * 0.5f);
            c.scale(s, s);

            RectF tile = new RectF(0f, 0f, 48f, 48f);
            float r = 10.5f;
            if ("facebook".equals(brand)) {
                bgPaint.setShader(null);
                bgPaint.setColor(0xFF1877F2);
                c.drawRoundRect(tile, r, r, bgPaint);

                // Centered white circle with bold blue "f" mark (matches official Facebook tile)
                fillPaint.setColor(Color.WHITE);
                c.drawCircle(24f, 24f, 12.6f, fillPaint);

                c.save();
                c.translate(9.6f, 9.6f);
                c.scale(1.2f, 1.2f);
                Path fPath = new Path();
                fPath.moveTo(13.6f, 23.0f);
                fPath.lineTo(13.6f, 14.3f);
                fPath.lineTo(16.2f, 14.3f);
                fPath.lineTo(16.6f, 11.3f);
                fPath.lineTo(13.6f, 11.3f);
                fPath.lineTo(13.6f, 9.5f);
                fPath.cubicTo(13.6f, 8.6f, 13.9f, 8.0f, 15.2f, 8.0f);
                fPath.lineTo(16.7f, 8.0f);
                fPath.lineTo(16.7f, 5.3f);
                fPath.cubicTo(16.4f, 5.3f, 15.4f, 5.2f, 14.3f, 5.2f);
                fPath.cubicTo(11.9f, 5.2f, 10.3f, 6.6f, 10.3f, 9.3f);
                fPath.lineTo(10.3f, 11.3f);
                fPath.lineTo(7.7f, 11.3f);
                fPath.lineTo(7.7f, 14.3f);
                fPath.lineTo(10.3f, 14.3f);
                fPath.lineTo(10.3f, 23.0f);
                fPath.close();
                fillPaint.setColor(0xFF1877F2);
                c.drawPath(fPath, fillPaint);
                c.restore();
            } else if ("youtube".equals(brand)) {
                bgPaint.setShader(null);
                bgPaint.setColor(0xFFFF0000);
                c.drawRoundRect(tile, r, r, bgPaint);

                // Solid white rounded play badge with centered red triangle cutout
                fillPaint.setColor(Color.WHITE);
                c.drawRoundRect(new RectF(9.8f, 14.2f, 38.2f, 33.8f), 5.6f, 5.6f, fillPaint);

                Path tri = new Path();
                tri.moveTo(21.2f, 19.6f);
                tri.lineTo(29.0f, 24.0f);
                tri.lineTo(21.2f, 28.4f);
                tri.close();
                fillPaint.setColor(0xFFFF0000);
                c.drawPath(tri, fillPaint);
            } else if ("instagram".equals(brand)) {
                bgPaint.setShader(new LinearGradient(
                        0f, 48f, 48f, 0f,
                        new int[]{0xFFFEDA75, 0xFFFA7E1E, 0xFFD62976, 0xFF962FBF, 0xFF4F5BD5},
                        new float[]{0f, 0.28f, 0.55f, 0.80f, 1f},
                        Shader.TileMode.CLAMP));
                c.drawRoundRect(tile, r, r, bgPaint);

                // White Instagram camera outline + lens ring + flash dot
                strokePaint.setColor(Color.WHITE);
                strokePaint.setStrokeWidth(2.65f);
                c.drawRoundRect(new RectF(12.2f, 12.2f, 35.8f, 35.8f), 6.8f, 6.8f, strokePaint);
                c.drawCircle(24f, 24f, 5.6f, strokePaint);
                fillPaint.setColor(Color.WHITE);
                c.drawCircle(30.6f, 17.4f, 1.55f, fillPaint);
            }
            c.restoreToCount(save);
        }

        @Override public void setAlpha(int alpha) { bgPaint.setAlpha(alpha); fillPaint.setAlpha(alpha); strokePaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { bgPaint.setColorFilter(cf); fillPaint.setColorFilter(cf); strokePaint.setColorFilter(cf); }
        @Override @SuppressWarnings("deprecation") public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Map legacy emoji markers to crisp geometric vector icon names. */
    public static String mapEmoji(String emoji) {
        if (emoji == null) return "info";
        String s = emoji.trim();
        if (s.contains("🏠")) return "home";
        if (s.contains("🗂") || s.contains("📁") || s.contains("📂")) return "folder";
        if (s.contains("📖")) return "book";
        if (s.contains("✂")) return "scissors";
        if (s.contains("💬")) return "chat";
        if (s.contains("☰")) return "menu";
        if (s.contains("🎙") || s.contains("🎤")) return "mic";
        if (s.contains("🤖") || s.contains("✨")) return "sparkles";
        if (s.contains("🧰") || s.contains("🎚")) return "sliders";
        if (s.contains("⚙")) return "settings";
        if (s.contains("👤")) return "user";
        if (s.contains("🔒") || s.contains("🛡") || s.contains("🛟")) return "shield";
        if (s.contains("📄") || s.contains("📋")) return "file_text";
        if (s.contains("ℹ")) return "info";
        if (s.contains("❓")) return "help";
        if (s.contains("🌐")) return "globe";
        if (s.contains("🔇") || s.contains("🤫")) return "volume_off";
        if (s.contains("🔊") || s.contains("🗣") || s.contains("🔉")) return "volume";
        if (s.contains("🔕")) return "bell_off";
        if (s.contains("🔔")) return "bell";
        if (s.contains("🔠")) return "type";
        if (s.contains("⏳") || s.contains("⏱")) return "clock";
        if (s.contains("🎯")) return "target";
        if (s.contains("🩺") || s.contains("📈") || s.contains("🔥")) return "activity";
        if (s.contains("⚡")) return "zap";
        if (s.contains("🚪")) return "logout";
        if (s.contains("👑")) return "crown";
        if (s.contains("⭐")) return "star";
        if (s.contains("▶")) return "play";
        if (s.contains("👂") || s.contains("🎧")) return "headphones";
        if (s.contains("⏩")) return "fast_forward";
        if (s.contains("🔁") || s.contains("↻")) return "refresh";
        if (s.contains("📍") || s.contains("👆") || s.contains("🎓")) return "compass";
        if (s.contains("🗑")) return "trash";
        if (s.contains("✉")) return "mail";
        if (s.contains("✓") || s.contains("✅")) return "check";
        return "sliders";
    }

    private static final class VectorDrawable extends Drawable {
        private final String name;
        private final int sizePx;
        private final Paint p;
        private final Paint fill;

        VectorDrawable(String name, int color, int sizePx) {
            this.name = name;
            this.sizePx = Math.max(1, sizePx);
            p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.9f);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);

            fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            fill.setColor(color);
            fill.setStyle(Paint.Style.FILL);
        }

        @Override public int getIntrinsicWidth() { return sizePx; }
        @Override public int getIntrinsicHeight() { return sizePx; }
        @Override public void setAlpha(int alpha) { p.setAlpha(alpha); fill.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); fill.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

        @Override
        public void draw(Canvas canvas) {
            android.graphics.Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            float s = Math.min(w, h) / 24f;
            canvas.save();
            canvas.translate(b.left + (w - 24f * s) * 0.5f, b.top + (h - 24f * s) * 0.5f);
            canvas.scale(s, s);
            drawPath(canvas);
            canvas.restore();
        }

        private void drawPath(Canvas c) {
            Path path = new Path();
            switch (name) {
                case "home":
                    path.moveTo(3.5f, 10.5f); path.lineTo(12f, 3.5f); path.lineTo(20.5f, 10.5f);
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(5.5f, 9.5f); path.lineTo(5.5f, 20f); path.lineTo(18.5f, 20f); path.lineTo(18.5f, 9.5f);
                    c.drawPath(path, p);
                    c.drawLine(9.5f, 20f, 9.5f, 13.5f, p);
                    c.drawLine(14.5f, 20f, 14.5f, 13.5f, p);
                    c.drawLine(9.5f, 13.5f, 14.5f, 13.5f, p);
                    break;
                case "folder":
                    path.moveTo(3f, 7f); path.quadTo(3f, 5f, 5f, 5f);
                    path.lineTo(9.5f, 5f); path.lineTo(11.5f, 7.5f);
                    path.lineTo(19f, 7.5f); path.quadTo(21f, 7.5f, 21f, 9.5f);
                    path.lineTo(21f, 18f); path.quadTo(21f, 20f, 19f, 20f);
                    path.lineTo(5f, 20f); path.quadTo(3f, 20f, 3f, 18f); path.close();
                    c.drawPath(path, p);
                    break;
                case "book":
                    path.moveTo(4f, 5.5f); path.quadTo(8f, 4f, 12f, 6.2f);
                    path.lineTo(12f, 19.5f); path.quadTo(8f, 17.5f, 4f, 19f); path.close();
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(20f, 5.5f); path.quadTo(16f, 4f, 12f, 6.2f);
                    path.lineTo(12f, 19.5f); path.quadTo(16f, 17.5f, 20f, 19f); path.close();
                    c.drawPath(path, p);
                    break;
                case "scissors":
                    c.drawCircle(6.5f, 6.5f, 2.8f, p);
                    c.drawCircle(6.5f, 17.5f, 2.8f, p);
                    c.drawLine(8.6f, 8.6f, 20f, 19f, p);
                    c.drawLine(8.6f, 15.4f, 20f, 5f, p);
                    break;
                case "chat":
                    path.moveTo(4f, 6f); path.quadTo(4f, 4f, 6f, 4f);
                    path.lineTo(18f, 4f); path.quadTo(20f, 4f, 20f, 6f);
                    path.lineTo(20f, 14.5f); path.quadTo(20f, 16.5f, 18f, 16.5f);
                    path.lineTo(9.5f, 16.5f); path.lineTo(4.5f, 20.5f); path.lineTo(4.5f, 16.5f);
                    path.quadTo(4f, 16.5f, 4f, 14.5f); path.close();
                    c.drawPath(path, p);
                    c.drawLine(8.5f, 9f, 15.5f, 9f, p);
                    c.drawLine(8.5f, 12.2f, 13f, 12.2f, p);
                    break;
                case "menu":
                    c.drawLine(4f, 7f, 20f, 7f, p);
                    c.drawLine(4f, 12f, 20f, 12f, p);
                    c.drawLine(4f, 17f, 15f, 17f, p);
                    break;
                case "mic":
                    c.drawRoundRect(new RectF(9f, 3f, 15f, 13.5f), 3f, 3f, p);
                    path.addArc(new RectF(5.5f, 7f, 18.5f, 17.5f), 0f, 180f);
                    c.drawPath(path, p);
                    c.drawLine(12f, 17.5f, 12f, 21f, p);
                    c.drawLine(8.5f, 21f, 15.5f, 21f, p);
                    break;
                case "sparkles":
                    path.moveTo(12f, 3f); path.lineTo(13.8f, 8.7f); path.lineTo(19.5f, 10.5f);
                    path.lineTo(13.8f, 12.3f); path.lineTo(12f, 18f); path.lineTo(10.2f, 12.3f);
                    path.lineTo(4.5f, 10.5f); path.lineTo(10.2f, 8.7f); path.close();
                    c.drawPath(path, p);
                    c.drawLine(18.5f, 4f, 18.5f, 7f, p);
                    c.drawLine(17f, 5.5f, 20f, 5.5f, p);
                    c.drawLine(5.5f, 16.5f, 5.5f, 19.5f, p);
                    c.drawLine(4f, 18f, 7f, 18f, p);
                    break;
                case "sliders":
                    c.drawLine(4f, 7f, 10f, 7f, p); c.drawLine(14f, 7f, 20f, 7f, p);
                    c.drawCircle(12f, 7f, 2f, p);
                    c.drawLine(4f, 12f, 6.5f, 12f, p); c.drawLine(10.5f, 12f, 20f, 12f, p);
                    c.drawCircle(8.5f, 12f, 2f, p);
                    c.drawLine(4f, 17f, 13.5f, 17f, p); c.drawLine(17.5f, 17f, 20f, 17f, p);
                    c.drawCircle(15.5f, 17f, 2f, p);
                    break;
                case "settings":
                    c.drawCircle(12f, 12f, 3.2f, p);
                    c.drawCircle(12f, 12f, 7.2f, p);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2.0 * i / 8.0;
                        c.drawLine(12f + (float) (Math.cos(a) * 7.2f), 12f + (float) (Math.sin(a) * 7.2f),
                                12f + (float) (Math.cos(a) * 9.8f), 12f + (float) (Math.sin(a) * 9.8f), p);
                    }
                    break;
                case "user":
                    c.drawCircle(12f, 8.2f, 3.6f, p);
                    path.addArc(new RectF(5f, 14f, 19f, 25f), 195f, 150f);
                    c.drawPath(path, p);
                    break;
                case "shield":
                    path.moveTo(12f, 3f); path.lineTo(19.5f, 6f);
                    path.lineTo(19.5f, 12f); path.quadTo(19.5f, 17.5f, 12f, 21f);
                    path.quadTo(4.5f, 17.5f, 4.5f, 12f); path.lineTo(4.5f, 6f); path.close();
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(9f, 12f); path.lineTo(11.2f, 14.2f); path.lineTo(15.5f, 9.8f);
                    c.drawPath(path, p);
                    break;
                case "file_text":
                    path.moveTo(6f, 3.5f); path.lineTo(14.5f, 3.5f); path.lineTo(19f, 8f);
                    path.lineTo(19f, 19.5f); path.quadTo(19f, 20.8f, 17.5f, 20.8f);
                    path.lineTo(6.5f, 20.8f); path.quadTo(5f, 20.8f, 5f, 19.5f);
                    path.lineTo(5f, 5f); path.quadTo(5f, 3.5f, 6f, 3.5f);
                    c.drawPath(path, p);
                    c.drawLine(8.5f, 12f, 15.5f, 12f, p);
                    c.drawLine(8.5f, 15.8f, 15.5f, 15.8f, p);
                    c.drawLine(8.5f, 8.2f, 11.5f, 8.2f, p);
                    break;
                case "mail":
                    c.drawRoundRect(new RectF(3f, 5.5f, 21f, 18.5f), 2.2f, 2.2f, p);
                    path.moveTo(3.5f, 6.5f); path.lineTo(12f, 13f); path.lineTo(20.5f, 6.5f);
                    c.drawPath(path, p);
                    break;
                case "info":
                    c.drawCircle(12f, 12f, 8.8f, p);
                    c.drawLine(12f, 11f, 12f, 16.2f, p);
                    c.drawCircle(12f, 7.8f, 0.9f, fill);
                    break;
                case "help":
                    c.drawCircle(12f, 12f, 8.8f, p);
                    path.addArc(new RectF(9.2f, 7.2f, 14.8f, 12f), 195f, 225f);
                    c.drawPath(path, p);
                    c.drawLine(12f, 12f, 12f, 13.8f, p);
                    c.drawCircle(12f, 16.7f, 0.9f, fill);
                    break;
                case "globe":
                    c.drawCircle(12f, 12f, 8.8f, p);
                    c.drawOval(new RectF(8.3f, 3.2f, 15.7f, 20.8f), p);
                    c.drawLine(3.4f, 12f, 20.6f, 12f, p);
                    break;
                case "volume":
                    path.moveTo(4f, 9.5f); path.lineTo(8.2f, 9.5f); path.lineTo(13f, 5.5f);
                    path.lineTo(13f, 18.5f); path.lineTo(8.2f, 14.5f); path.lineTo(4f, 14.5f); path.close();
                    c.drawPath(path, p);
                    path.reset();
                    path.addArc(new RectF(13f, 8.5f, 17.5f, 15.5f), -50f, 100f);
                    c.drawPath(path, p);
                    path.reset();
                    path.addArc(new RectF(14.2f, 5.8f, 20.8f, 18.2f), -50f, 100f);
                    c.drawPath(path, p);
                    break;
                case "volume_off":
                    path.moveTo(4f, 9.5f); path.lineTo(8.2f, 9.5f); path.lineTo(13f, 5.5f);
                    path.lineTo(13f, 18.5f); path.lineTo(8.2f, 14.5f); path.lineTo(4f, 14.5f); path.close();
                    c.drawPath(path, p);
                    c.drawLine(16f, 9.5f, 20.5f, 14.5f, p);
                    c.drawLine(20.5f, 9.5f, 16f, 14.5f, p);
                    break;
                case "bell":
                    path.moveTo(6f, 16.5f); path.lineTo(6f, 10.5f);
                    path.addArc(new RectF(6f, 4.5f, 18f, 16.5f), 180f, 180f);
                    path.lineTo(18f, 16.5f); path.lineTo(20f, 18f); path.lineTo(4f, 18f); path.close();
                    c.drawPath(path, p);
                    c.drawLine(10f, 20.4f, 14f, 20.4f, p);
                    break;
                case "bell_off":
                    path.moveTo(6f, 16.5f); path.lineTo(6f, 10.5f);
                    path.addArc(new RectF(6f, 4.5f, 18f, 16.5f), 180f, 180f);
                    path.lineTo(18f, 16.5f); path.lineTo(20f, 18f); path.lineTo(4f, 18f); path.close();
                    c.drawPath(path, p);
                    c.drawLine(4f, 4f, 20f, 20f, p);
                    break;
                case "type":
                    c.drawLine(5f, 5.5f, 19f, 5.5f, p);
                    c.drawLine(12f, 5.5f, 12f, 19.5f, p);
                    c.drawLine(8.5f, 19.5f, 15.5f, 19.5f, p);
                    break;
                case "clock":
                    c.drawCircle(12f, 12f, 8.8f, p);
                    c.drawLine(12f, 7f, 12f, 12.2f, p);
                    c.drawLine(12f, 12.2f, 15.8f, 14.5f, p);
                    break;
                case "target":
                    c.drawCircle(12f, 12f, 8.5f, p);
                    c.drawCircle(12f, 12f, 4.5f, p);
                    c.drawCircle(12f, 12f, 1.3f, fill);
                    break;
                case "activity":
                    path.moveTo(3f, 12.5f); path.lineTo(7f, 12.5f); path.lineTo(9.8f, 6f);
                    path.lineTo(14f, 18.5f); path.lineTo(16.8f, 12.5f); path.lineTo(21f, 12.5f);
                    c.drawPath(path, p);
                    break;
                case "zap":
                    path.moveTo(13.2f, 3f); path.lineTo(5f, 13.5f); path.lineTo(11.5f, 13.5f);
                    path.lineTo(10.8f, 21f); path.lineTo(19f, 10.5f); path.lineTo(12.5f, 10.5f); path.close();
                    c.drawPath(path, p);
                    break;
                case "logout":
                    path.moveTo(9f, 4f); path.lineTo(5.5f, 4f);
                    path.quadTo(4f, 4f, 4f, 5.5f); path.lineTo(4f, 18.5f);
                    path.quadTo(4f, 20f, 5.5f, 20f); path.lineTo(9f, 20f);
                    c.drawPath(path, p);
                    c.drawLine(10f, 12f, 20f, 12f, p);
                    path.reset();
                    path.moveTo(16f, 8f); path.lineTo(20f, 12f); path.lineTo(16f, 16f);
                    c.drawPath(path, p);
                    break;
                case "crown":
                    path.moveTo(3.5f, 18f); path.lineTo(5f, 7.5f); path.lineTo(9.5f, 12f);
                    path.lineTo(12f, 6f); path.lineTo(14.5f, 12f); path.lineTo(19f, 7.5f);
                    path.lineTo(20.5f, 18f); path.close();
                    c.drawPath(path, p);
                    break;
                case "star":
                    path.moveTo(12f, 3.5f); path.lineTo(14.7f, 9f); path.lineTo(20.6f, 9.8f);
                    path.lineTo(16.3f, 14f); path.lineTo(17.3f, 20f); path.lineTo(12f, 17.2f);
                    path.lineTo(6.7f, 20f); path.lineTo(7.7f, 14f); path.lineTo(3.4f, 9.8f);
                    path.lineTo(9.3f, 9f); path.close();
                    c.drawPath(path, p);
                    break;
                case "code":
                    path.moveTo(8.5f, 7f); path.lineTo(3.5f, 12f); path.lineTo(8.5f, 17f);
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(15.5f, 7f); path.lineTo(20.5f, 12f); path.lineTo(15.5f, 17f);
                    c.drawPath(path, p);
                    break;
                case "play":
                    path.moveTo(7f, 5f); path.lineTo(19f, 12f); path.lineTo(7f, 19f); path.close();
                    c.drawPath(path, fill);
                    break;
                case "chevron_right":
                    path.moveTo(9.5f, 6.5f); path.lineTo(15f, 12f); path.lineTo(9.5f, 17.5f);
                    c.drawPath(path, p);
                    break;
                case "arrow_left":
                    c.drawLine(19.5f, 12f, 5f, 12f, p);
                    path.moveTo(10.5f, 6.5f); path.lineTo(5f, 12f); path.lineTo(10.5f, 17.5f);
                    c.drawPath(path, p);
                    break;
                case "list":
                    c.drawCircle(5.5f, 7f, 1.1f, fill); c.drawLine(9.5f, 7f, 20f, 7f, p);
                    c.drawCircle(5.5f, 12f, 1.1f, fill); c.drawLine(9.5f, 12f, 20f, 12f, p);
                    c.drawCircle(5.5f, 17f, 1.1f, fill); c.drawLine(9.5f, 17f, 20f, 17f, p);
                    break;
                case "edit":
                    path.moveTo(4f, 20f); path.lineTo(8.5f, 19f); path.lineTo(19f, 8.5f);
                    path.lineTo(15.5f, 5f); path.lineTo(5f, 15.5f); path.close();
                    c.drawPath(path, p);
                    break;
                case "refresh":
                    path.addArc(new RectF(4.5f, 4.5f, 19.5f, 19.5f), -30f, 300f);
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(15.5f, 4.5f); path.lineTo(19.5f, 4.5f); path.lineTo(19.5f, 8.5f);
                    c.drawPath(path, p);
                    break;
                case "moon":
                    path.moveTo(18.5f, 14.5f);
                    path.cubicTo(13.5f, 15.8f, 9f, 11.5f, 10.5f, 6f);
                    path.cubicTo(6.2f, 7f, 3.8f, 11.8f, 5.5f, 16f);
                    path.cubicTo(7.2f, 20.2f, 12.2f, 21.8f, 16.5f, 19.5f);
                    path.cubicTo(17.7f, 18.8f, 18.6f, 17f, 18.5f, 14.5f);
                    c.drawPath(path, p);
                    break;
                case "fast_forward":
                    path.moveTo(4f, 7f); path.lineTo(11f, 12f); path.lineTo(4f, 17f); path.close();
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(12.5f, 7f); path.lineTo(19.5f, 12f); path.lineTo(12.5f, 17f); path.close();
                    c.drawPath(path, p);
                    break;
                case "headphones":
                    path.addArc(new RectF(4.5f, 5f, 19.5f, 19f), 180f, 180f);
                    c.drawPath(path, p);
                    c.drawRoundRect(new RectF(4f, 13f, 8f, 19.5f), 1.5f, 1.5f, p);
                    c.drawRoundRect(new RectF(16f, 13f, 20f, 19.5f), 1.5f, 1.5f, p);
                    break;
                case "compass":
                    c.drawCircle(12f, 12f, 8.8f, p);
                    path.moveTo(15.5f, 8.5f); path.lineTo(13.2f, 13.2f);
                    path.lineTo(8.5f, 15.5f); path.lineTo(10.8f, 10.8f); path.close();
                    c.drawPath(path, p);
                    break;
                case "trending":
                    path.moveTo(3.5f, 17f); path.lineTo(9.5f, 11f);
                    path.lineTo(13.5f, 15f); path.lineTo(20.5f, 7f);
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(15.5f, 7f); path.lineTo(20.5f, 7f); path.lineTo(20.5f, 12f);
                    c.drawPath(path, p);
                    break;
                case "check":
                    path.moveTo(5f, 12.5f); path.lineTo(10f, 17.5f); path.lineTo(19.5f, 7.5f);
                    c.drawPath(path, p);
                    break;
                case "trash":
                    c.drawLine(4.5f, 6.5f, 19.5f, 6.5f, p);
                    c.drawRoundRect(new RectF(6.5f, 6.5f, 17.5f, 20f), 1.6f, 1.6f, p);
                    c.drawLine(9.5f, 4f, 14.5f, 4f, p);
                    c.drawLine(10f, 10.5f, 10f, 16.5f, p);
                    c.drawLine(14f, 10.5f, 14f, 16.5f, p);
                    break;
                case "chevron_down":
                    path.moveTo(6.5f, 9.5f); path.lineTo(12f, 15f); path.lineTo(17.5f, 9.5f);
                    c.drawPath(path, p);
                    break;
                case "send":
                    path.moveTo(21f, 3.5f); path.lineTo(10.5f, 13.5f);
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(21f, 3.5f); path.lineTo(14.5f, 20.5f);
                    path.lineTo(10.5f, 13.5f); path.lineTo(3.5f, 9.5f); path.close();
                    c.drawPath(path, p);
                    break;
                case "image":
                    c.drawRoundRect(new RectF(3.5f, 4.5f, 20.5f, 19.5f), 2.2f, 2.2f, p);
                    c.drawCircle(8.5f, 9.5f, 1.6f, fill);
                    path.moveTo(4f, 17.5f); path.lineTo(9.5f, 12.5f);
                    path.lineTo(14f, 16.5f); path.lineTo(16.8f, 13.8f); path.lineTo(20f, 17.5f);
                    c.drawPath(path, p);
                    break;
                case "x":
                    c.drawLine(6.5f, 6.5f, 17.5f, 17.5f, p);
                    c.drawLine(17.5f, 6.5f, 6.5f, 17.5f, p);
                    break;
                case "youtube":
                    c.drawRoundRect(new RectF(2.8f, 5.5f, 21.2f, 18.5f), 4f, 4f, p);
                    path.moveTo(10f, 9f); path.lineTo(15.6f, 12f); path.lineTo(10f, 15f); path.close();
                    c.drawPath(path, fill);
                    break;
                case "instagram":
                    c.drawRoundRect(new RectF(3.5f, 3.5f, 20.5f, 20.5f), 5f, 5f, p);
                    c.drawCircle(12f, 12f, 3.8f, p);
                    c.drawCircle(17.1f, 6.9f, 1.05f, fill);
                    break;
                case "facebook":
                    c.drawCircle(12f, 12f, 9.2f, p);
                    path.moveTo(13.2f, 20.8f); path.lineTo(13.2f, 12.2f);
                    path.lineTo(15.6f, 12.2f);
                    c.drawPath(path, p);
                    path.reset();
                    path.moveTo(13.2f, 12.2f); path.lineTo(13.2f, 9.8f);
                    path.quadTo(13.2f, 7.6f, 15.6f, 7.6f);
                    path.lineTo(16.2f, 7.6f);
                    c.drawPath(path, p);
                    c.drawLine(10.6f, 12.2f, 13.2f, 12.2f, p);
                    break;
                default:
                    c.drawCircle(12f, 12f, 6.5f, p);
                    break;
            }
        }
    }
}
