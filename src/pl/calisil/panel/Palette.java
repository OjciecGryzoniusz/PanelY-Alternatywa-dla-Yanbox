package pl.calisil.panel;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;

final class Palette {
    static final int[] ACCENTS = {0xffffcf50, 0xff81c4ff, 0xff77e1ad};
    static final String[] NAMES = {"Żółty", "Niebieski", "Zielony"};

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }
    static int choice(Context c) {
        return Math.max(0, Math.min(ACCENTS.length-1, prefs(c).getInt("theme",0)));
    }
    static boolean dynamic(Context c) {
        return prefs(c).getBoolean("dynamic", false);
    }
    static int accent(Context c) {
        int base = ACCENTS[choice(c)];
        if (!dynamic(c)) return base;
        if (Build.VERSION.SDK_INT >= 31) {
            try { return c.getColor(android.R.color.system_accent1_200); }
            catch (RuntimeException ignored) { return base; }
        }
        return prefs(c).getInt("wallColor", base);
    }
    // Older Android exposes a palette, without granting access to the wallpaper image.
    static Integer wallpaper(Context c) {
        try {
            WallpaperColors colors = WallpaperManager.getInstance(c)
                    .getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if (colors == null) return null;
            Color color = colors.getPrimaryColor();
            float[] hsv = new float[3];
            Color.colorToHSV(color.toArgb(), hsv);
            if (hsv[1] < .07f && colors.getSecondaryColor()!=null)
                Color.colorToHSV(colors.getSecondaryColor().toArgb(), hsv);
            if (hsv[1] < .07f) return 0xffd5dce2;
            hsv[1] = Math.max(.29f, Math.min(.60f, hsv[1]));
            hsv[2] = .99f;
            // Keep dark text on a light accent, including deep blue wallpapers.
            while (Color.luminance(Color.HSVToColor(hsv)) < .49f && hsv[1]>.10f) hsv[1]-=.04f;
            return Color.HSVToColor(hsv);
        } catch (RuntimeException ignored) { return null; }
    }
    static int mix(int a, int b, int percent) {
        return Color.rgb((Color.red(a)*(100-percent)+Color.red(b)*percent)/100,
                (Color.green(a)*(100-percent)+Color.green(b)*percent)/100,
                (Color.blue(a)*(100-percent)+Color.blue(b)*percent)/100);
    }
}
