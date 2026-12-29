package pl.calisil.panel;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** One small reusable alpha mask. Colour, scale and opacity follow the current theme. */
final class RatBackground extends Drawable {
    private static Bitmap mask;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final int base;
    private final Paint shade=new Paint();
    RatBackground(Resources resources,int bg,int accent) {
        base=bg;
        if(mask==null) {
            BitmapFactory.Options opts=new BitmapFactory.Options();
            opts.inSampleSize=2;
            Bitmap original=BitmapFactory.decodeResource(resources,R.drawable.rat_pattern,opts);
            mask=original.extractAlpha();
            original.recycle();
        }
        BitmapShader pattern=new BitmapShader(mask,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
        Matrix matrix=new Matrix();
        float scale=resources.getDisplayMetrics().density*174f/mask.getWidth();
        matrix.setScale(scale,scale);
        pattern.setLocalMatrix(matrix);
        ink.setShader(pattern);
        ink.setColor(accent);
        // Some Android 9 GPU drivers ignore paint alpha on ALPHA_8 bitmap shaders.
        shade.setColor(base);
        setAlpha(255);
    }
    @Override public void draw(Canvas canvas) {
        canvas.drawColor(base);
        canvas.drawRect(getBounds(),ink);
        canvas.drawRect(getBounds(),shade);
    }
    @Override public void setAlpha(int a) { shade.setAlpha(255-a*85/255);invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter f) { ink.setColorFilter(f);invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
