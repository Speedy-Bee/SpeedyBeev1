package com.speedbee.control;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

/**
 * Boton de control con estilo SpeedyBee.
 *  - ROUND: panel con boton circular grande y flecha (avance, retroceso, giros)
 *  - ARROW: flecha sola
 *  - STOP:  octogono rojo
 * angle: direccion de la flecha en grados (0 = arriba, 90 = derecha ...)
 */
public class ControlButton extends View {

    public static final int ROUND = 0;
    public static final int ARROW = 1;
    public static final int STOP = 2;

    public interface Listener {
        void onChange(ControlButton b, boolean pressed);
    }

    private static final int AMBER = 0xFFEEB429;
    private static final int AMBER_LIGHT = 0xFFFFD873;
    private static final int PANEL_TOP = 0xFF222A35;
    private static final int PANEL_BOTTOM = 0xFF171C24;
    private static final int LINE = 0xFF2E3846;

    private final int style;
    private final float angle;
    private boolean pressed = false;
    private Listener listener;
    public Object tag2;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow = new Path();
    private final RectF r = new RectF();

    public ControlButton(Context c, int style, float angle) {
        super(c);
        this.style = style;
        this.angle = angle;
        setLayerType(LAYER_TYPE_SOFTWARE, null); // sombras/brillos
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public boolean isDown() {
        return pressed;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (style == ROUND) drawRound(c, w, h);
        else if (style == STOP) drawStop(c, w, h);
        else drawArrowOnly(c, w, h);
    }

    // ---------- Panel con boton redondo ----------
    private void drawRound(Canvas c, float w, float h) {
        float rad = dp(14);
        float m = dp(2);
        r.set(m, m, w - m, h - m);

        // Panel
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, PANEL_TOP, PANEL_BOTTOM, Shader.TileMode.CLAMP));
        c.drawRoundRect(r, rad, rad, p);
        p.setShader(null);

        // Lineas diagonales suaves en el fondo del panel
        p.setColor(0x10EEB429);
        p.setStrokeWidth(dp(1));
        float step = dp(14);
        for (float x = -h; x < w; x += step) c.drawLine(x, h, x + h, 0, p);

        // Borde
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(2));
        p.setColor(pressed ? AMBER : LINE);
        c.drawRoundRect(r, rad, rad, p);

        // Esquinas ambar (detalle)
        p.setColor(AMBER);
        p.setStrokeWidth(dp(3));
        float k = dp(14), e = dp(7);
        c.drawLine(e, e + k, e, e, p); c.drawLine(e, e, e + k, e, p);
        c.drawLine(w - e - k, h - e, w - e, h - e, p); c.drawLine(w - e, h - e, w - e, h - e - k, p);

        // Boton circular
        float cx = w / 2, cy = h / 2;
        float R = Math.min(w, h) * 0.38f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66000000);
        c.drawCircle(cx, cy + dp(4), R, p);                       // sombra
        p.setShader(new LinearGradient(0, cy - R, 0, cy + R,
                pressed ? 0xFF3A3220 : 0xFF2C3440, pressed ? 0xFF1B160C : 0xFF0D1015, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, R, p);
        p.setShader(null);
        // aro ambar
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(pressed ? 5 : 3));
        p.setColor(pressed ? AMBER_LIGHT : AMBER);
        c.drawCircle(cx, cy, R, p);
        // brillo superior
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx - R * 0.3f, cy - R * 0.45f, R * 0.8f,
                0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, R * 0.92f, p);
        p.setShader(null);

        // Halo al presionar
        if (pressed) {
            p.setShader(new RadialGradient(cx, cy, R * 1.35f, 0x55EEB429, 0x00EEB429, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, R * 1.35f, p);
            p.setShader(null);
        }

        drawTriangle(c, cx, cy, R * 0.55f, pressed ? AMBER_LIGHT : AMBER);
    }

    // ---------- Boton STOP (octogono rojo) ----------
    private void drawStop(Canvas c, float w, float h) {
        float cx = w / 2, cy = h / 2;
        float R = Math.min(w, h) * 0.47f;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        if (pressed) {
            p.setShader(new RadialGradient(cx, cy, R * 1.25f, 0x88FF3B30, 0x00FF3B30, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, R * 1.25f, p);
            p.setShader(null);
        }
        arrow.reset();
        for (int i = 0; i < 8; i++) {
            double a = Math.toRadians(22.5 + 45 * i);
            float x = cx + (float) Math.cos(a) * R, y = cy + (float) Math.sin(a) * R;
            if (i == 0) arrow.moveTo(x, y); else arrow.lineTo(x, y);
        }
        arrow.close();
        p.setColor(0x66000000);
        c.save(); c.translate(0, dp(3)); c.drawPath(arrow, p); c.restore();
        p.setShader(new LinearGradient(0, cy - R, 0, cy + R,
                pressed ? 0xFFFF6B5E : 0xFFE5392B, pressed ? 0xFFE5392B : 0xFF9E1B12, Shader.TileMode.CLAMP));
        c.drawPath(arrow, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(2.5f));
        p.setColor(0xFFFFFFFF);
        c.save(); c.scale(0.86f, 0.86f, cx, cy); c.drawPath(arrow, p); c.restore();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        p.setTextSize(R * 0.48f);
        c.drawText("STOP", cx, cy + R * 0.17f, p);
        p.setFakeBoldText(false);
    }

    // ---------- Flecha sola ----------
    private void drawArrowOnly(Canvas c, float w, float h) {
        float cx = w / 2, cy = h / 2;
        float s = Math.min(w, h) * 0.46f;

        c.save();
        c.rotate(angle, cx, cy);
        arrow.reset();
        // flecha gruesa: punta + cuerpo
        arrow.moveTo(cx, cy - s);
        arrow.lineTo(cx + s * 0.85f, cy - s * 0.05f);
        arrow.lineTo(cx + s * 0.38f, cy - s * 0.05f);
        arrow.lineTo(cx + s * 0.38f, cy + s * 0.85f);
        arrow.lineTo(cx - s * 0.38f, cy + s * 0.85f);
        arrow.lineTo(cx - s * 0.38f, cy - s * 0.05f);
        arrow.lineTo(cx - s * 0.85f, cy - s * 0.05f);
        arrow.close();

        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        if (pressed) {
            p.setShader(new RadialGradient(cx, cy, s * 1.3f, 0x66EEB429, 0x00EEB429, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, s * 1.3f, p);
            p.setShader(null);
        }
        p.setColor(0x66000000);
        c.save();
        c.translate(0, dp(3));
        c.drawPath(arrow, p);
        c.restore();
        p.setShader(new LinearGradient(0, cy - s, 0, cy + s,
                pressed ? AMBER_LIGHT : AMBER, pressed ? AMBER : 0xFFB8860B, Shader.TileMode.CLAMP));
        c.drawPath(arrow, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(2));
        p.setColor(pressed ? 0xFFFFFFFF : 0xFF0D1015);
        c.drawPath(arrow, p);
        c.restore();
    }

    private void drawTriangle(Canvas c, float cx, float cy, float s, int color) {
        c.save();
        c.rotate(angle, cx, cy);
        arrow.reset();
        arrow.moveTo(cx, cy - s);
        arrow.lineTo(cx + s * 0.9f, cy + s * 0.6f);
        arrow.lineTo(cx - s * 0.9f, cy + s * 0.6f);
        arrow.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, cy - s, 0, cy + s, color, 0xFFB8860B, Shader.TileMode.CLAMP));
        c.drawPath(arrow, p);
        p.setShader(null);
        c.restore();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                set(true);
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                set(false);
                return true;
        }
        return true;
    }

    public void release() {
        set(false);
    }

    private void set(boolean v) {
        if (pressed == v) return;
        pressed = v;
        if (v) performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        invalidate();
        if (listener != null) listener.onChange(this, v);
    }
}
