package inari;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Matrix;
import android.graphics.Shader;

/** Paints a photo that is already loaded into a box of any size. No copy of the photo is made. */
final class Photos {
    private Photos() {}

    /** A shader that fills a box of this size, placed at 0,0, with the middle of the photo. */
    static Shader fill(Bitmap photo, float width, float height) {
        // A photo already cut to a circle has clear corners: the box is then taken from inside the circle.
        boolean circle = photo.getConfig() != Bitmap.Config.HARDWARE && photo.getPixel(1, 1) >>> 24 < 128;
        float scale = (circle ? 1.3f : 1) * Math.max(width / photo.getWidth(), height / photo.getHeight());
        Matrix place = new Matrix();
        place.setScale(scale, scale);
        place.postTranslate((width - photo.getWidth() * scale) / 2, (height - photo.getHeight() * scale) / 2);
        BitmapShader shader = new BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        shader.setLocalMatrix(place);
        return shader;
    }
}
