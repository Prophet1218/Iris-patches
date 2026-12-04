package app.iris.extension;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Glass top bar: Instagram's header ("action_bar_container": logo / title, +, heart) becomes a
 * band of liquid glass that runs up through the status bar. The feed underneath is blurred by the
 * lens; the header's own icons and text are drawn again, crisp, on top of the glass (the original
 * header is made invisible, but keeps working: taps still go to it).
 */
final class HeaderGlass {
    private final Activity act;
    private final FrameLayout decor;
    private final View content;
    private final float d;
    private final int headerId;
    private View header;
    private final Ghost ghost;
    private final Set<Drawable> cleared = Collections.newSetFromMap(new WeakHashMap<>());
    private GlassSkin frost;
    private boolean night;
    private boolean lensOn;
    private final int[] loc = new int[2];
    private final int[] loc2 = new int[2];
    /** The band in content coordinates (empty = no band). */
    private float bandBottom = 0f;
    private boolean visible = false;

    HeaderGlass(Activity a, FrameLayout decor, View content, boolean night, boolean lensOn, int insertAt) {
        this.act = a;
        this.decor = decor;
        this.content = content;
        this.d = a.getResources().getDisplayMetrics().density;
        this.night = night;
        this.lensOn = lensOn;
        headerId = a.getResources().getIdentifier("action_bar_container", "id", a.getPackageName());
        ghost = new Ghost(a);
        decor.addView(ghost, insertAt, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        frost = GlassSkin.forSurface(d, night, lensOn);
        frost.cornerRadius = 0f;
    }

    private boolean headerOn = false;

    /**
     * Called every frame; puts the band into lens slot [slot]. [statusTop]: height of the status
     * bar; [statusBand]: the page under the status bar is scrolled, so the status bar gets glass
     * even when Instagram has hidden its header.
     */
    void frame(LensEffect lens, int slot, int statusTop, boolean statusBand) {
        if (headerId != 0 && (header == null || !header.isAttachedToWindow())) header = decor.findViewById(headerId);
        View h = header;
        float bottom = 0f;
        headerOn = h != null && h.isShown() && h.getWidth() > 0 && h.getHeight() > 0;
        if (headerOn) {
            clearBackgrounds(h, 0);
            if (h.getAlpha() != 0f) h.setAlpha(0f);
            h.getLocationInWindow(loc);
            content.getLocationInWindow(loc2);
            bottom = loc[1] - loc2[1] + h.getHeight() * h.getScaleY();
            headerOn = bottom > statusTop + 1f;
        }
        if (statusBand) bottom = Math.max(bottom, statusTop);
        bandBottom = Math.max(0f, bottom);
        boolean show = bandBottom > 1f;
        visible = show;
        if (lens != null) {
            if (show) {
                // a flat band: frosted blur, almost no bending, the edge light along its bottom edge
                lens.setSlot(slot, -2f * d, -2f * d, content.getWidth() + 2f * d, bandBottom, 1f, 14f * d, 1f, -0.3f);
            } else {
                lens.clearSlot(slot);
            }
        }
        ghost.invalidate();
    }

    /** Makes the header's backgrounds transparent, so the glass shows through. */
    private void clearBackgrounds(View v, int depth) {
        Drawable bg = v.getBackground();
        if (bg != null && !cleared.contains(bg)) {
            Drawable m = bg.mutate();
            m.setAlpha(0);
            cleared.add(m);
            cleared.add(bg);
        }
        if (depth < 3 && v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                // only the frames that span the whole header, not the buttons
                if (c.getWidth() >= v.getWidth() - 2) clearBackgrounds(c, depth + 1);
            }
        }
    }

    void restore() {
        try {
            if (header != null) header.setAlpha(1f);
            for (Drawable dr : cleared) dr.setAlpha(255);
            decor.removeView(ghost);
        } catch (Throwable ignored) { }
    }

    /** Draws the frost of the band and the header's content on top of it. */
    private final class Ghost extends View {
        private final int[] own = new int[2];
        private final int[] hl = new int[2];

        Ghost(Context c) {
            super(c);
            setClickable(false);
            setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override
        public boolean onTouchEvent(android.view.MotionEvent e) { return false; }

        @Override
        protected void onDraw(Canvas canvas) {
            View h = header;
            if (!visible) return;
            getLocationInWindow(own);
            content.getLocationInWindow(loc2);
            float top = loc2[1] - own[1];
            frost.setBounds(0, (int) top - 4, getWidth(), (int) (top + bandBottom));
            frost.draw(canvas);
            if (!headerOn || h == null) return;
            h.getLocationInWindow(hl);
            int s = canvas.save();
            canvas.translate(hl[0] - own[0], hl[1] - own[1]);
            canvas.scale(h.getScaleX(), h.getScaleY());
            h.draw(canvas);
            canvas.restoreToCount(s);
        }
    }
}
