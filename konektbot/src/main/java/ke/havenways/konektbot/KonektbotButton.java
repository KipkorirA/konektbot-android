package ke.havenways.konektbot;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageButton;

/**
 * A round chat button (56 dp) that opens the chat. Put it in any layout:
 *
 * <pre>
 * &lt;ke.havenways.konektbot.KonektbotButton
 *     android:layout_width="wrap_content"
 *     android:layout_height="wrap_content"
 *     android:layout_gravity="bottom|end"
 *     android:layout_margin="16dp" /&gt;
 * </pre>
 *
 * Change its colour with {@link #setColor(int)}; the icon turns black or white to stay readable.
 */
public class KonektbotButton extends ImageButton {

    private static final int SIZE_DP = 56;
    private GradientDrawable circle;

    public KonektbotButton(Context context) {
        this(context, null);
    }

    public KonektbotButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), circle, null));
        setImageResource(R.drawable.konektbot_ic_chat);
        setScaleType(ScaleType.CENTER);
        setContentDescription(context.getString(R.string.konektbot_open_chat));
        setElevation(6 * getResources().getDisplayMetrics().density);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        setColor(getResources().getColor(R.color.konektbot_ink));
        setOnClickListener(v -> Konektbot.open(getContext()));
    }

    /** The button's colour (your chat colour, for example). */
    public void setColor(int color) {
        circle.setColor(color);
        double light = 0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color);
        setImageTintList(ColorStateList.valueOf(light > 115 ? 0xFF18181B : Color.WHITE));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = Math.round(SIZE_DP * getResources().getDisplayMetrics().density);
        setMeasuredDimension(resolveSize(size, widthMeasureSpec), resolveSize(size, heightMeasureSpec));
    }
}
