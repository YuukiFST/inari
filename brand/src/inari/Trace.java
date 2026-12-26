package inari;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** The icons of the settings, written as short outlines on the 24 x 24 grid of Icon. */
final class Trace {
    /** M, L, C and Z as in SVG, with a space after each letter; O is a circle and R a rounded box with its radius. */
    private static final String[] OUTLINES = {
        "M 14.5 5.5 L 8 12 L 14.5 18.5",  // back
        "M 6 16.5 L 6 11 C 6 6.3 11.2 3.4 15.7 6.3 M 18 11 L 18 16.5 L 6 16.5 M 10.5 20 L 13.5 20 M 4 4 L 20 20",  // silent
        "M 6 16.5 L 6 11 C 6 3 18 3 18 11 L 18 16.5 Z M 10.5 20 L 13.5 20",  // bell
        "M 3 12 C 5.5 8 8.5 6 12 6 C 15.5 6 18.5 8 21 12 C 18.5 16 15.5 18 12 18 C 8.5 18 5.5 16 3 12 Z O 12 12 2.6",  // eye
        "M 3 12.5 L 7 16.5 L 15 7.5 M 12 16 L 12.5 16.5 L 20.5 7.5",  // ticks
        "R 5 10.5 19 20 3 M 8.5 10.5 L 8.5 8 C 8.5 3.3 15.5 3.3 15.5 8 L 15.5 10.5",  // lock
        "R 4 5 17 11 3 R 8 14 20 20 3",  // chat
        "M 4 18 L 9 6 L 14 18 M 5.7 14 L 12.3 14 M 20 12 L 20 18 O 17.4 15 2.6",  // letters
        "M 5 5 L 19 5 L 19 15 L 11 15 L 7 19 L 7 15 L 5 15 Z",  // message
        "R 4 4.5 20 19.5 3.5 M 5 16 L 9.5 11.5 L 13.5 15.5 L 15.5 13.5 L 19 17",  // picture
        "M 12 4 L 12 14 M 8 10.5 L 12 14.5 L 16 10.5 M 5 19.5 L 19 19.5",  // save
        "M 5 7 L 19 7 M 9 7 L 9 4.5 L 15 4.5 L 15 7 M 7 7 L 8 19.5 L 16 19.5 L 17 7",  // bin
        "M 12 4 L 12 20 M 8 8 L 12 4 L 16 8 M 8 16 L 12 20 L 16 16"};  // move

    private Trace() {}

    static void draw(int which, Path path, Canvas canvas, Paint paint) {
        String[] said = OUTLINES[which].split(" ");
        for (int i = 0; i < said.length; ) {
            char what = said[i].charAt(0);
            int size = what == 'C' ? 6 : what == 'O' ? 3 : what == 'R' ? 5 : what == 'Z' ? 0 : 2;
            float[] at = new float[size];
            for (int n = 0; n < size; n++) {
                at[n] = Float.parseFloat(said[i + 1 + n]);
            }
            i += 1 + size;
            switch (what) {
                case 'M':
                    path.moveTo(at[0], at[1]);
                    break;
                case 'L':
                    path.lineTo(at[0], at[1]);
                    break;
                case 'C':
                    path.cubicTo(at[0], at[1], at[2], at[3], at[4], at[5]);
                    break;
                case 'O':
                    path.addCircle(at[0], at[1], at[2], Path.Direction.CW);
                    break;
                case 'R':
                    path.addRoundRect(at[0], at[1], at[2], at[3], at[4], at[4], Path.Direction.CW);
                    break;
                default:
                    path.close();
            }
        }
        canvas.drawPath(path, paint);
    }
}
