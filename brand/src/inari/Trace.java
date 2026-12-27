package inari;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** The icons of the settings and the menu, written as short outlines on the 24 x 24 grid of Icon. */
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
        "M 12 4 L 12 20 M 8 8 L 12 4 L 16 8 M 8 16 L 12 20 L 16 16",  // move
        "O 12 7 3.3 O 6.3 16.5 3.3 M 17.7 13.2 L 17.7 19.8 M 14.4 16.5 L 21 16.5",  // new group
        "M 12 4 L 14.3 9.4 L 20.2 9.9 L 15.7 13.8 L 17.1 19.6 L 12 16.5 L 6.9 19.6 L 8.3 13.8 L 3.8 9.9 L 9.7 9.4 Z",  // starred
        "M 12 3 C 13.1 3 13.8 4.2 13.8 5.6 L 13.8 9.2 L 20.5 13.2 L 20.5 15.2 L 13.8 13.3 L 13.8 17.2 L 16.2 19 L 16.2 "
                + "20.7 L 12 19.6 L 7.8 20.7 L 7.8 19 L 10.2 17.2 L 10.2 13.3 L 3.5 15.2 L 3.5 13.2 L 10.2 9.2 L 10.2 5.6 C 10.2 "
                + "4.2 10.9 3 12 3 Z",  // airplane
        "M 5 20 L 5 11 C 5 1.8 19 1.8 19 11 L 19 20 L 16.7 18 L 14.3 20 L 12 18 L 9.7 20 L 7.3 18 Z M 9.3 10.8 L 9.3 11.4 "
                + "M 14.7 10.8 L 14.7 11.4",  // ghost
        "M 10.2 5.3 L 10.5 3 L 13.5 3 L 13.8 5.3 L 15.4 6 L 17.3 4.6 L 19.4 6.7 L 18 8.6 L 18.7 10.2 L 21 10.5 L 21 13.5 "
                + "L 18.7 13.8 L 18 15.4 L 19.4 17.3 L 17.3 19.4 L 15.4 18 L 13.8 18.7 L 13.5 21 L 10.5 21 L 10.2 18.7 L 8.6 18 L "
                + "6.7 19.4 L 4.6 17.3 L 6 15.4 L 5.3 13.8 L 3 13.5 L 3 10.5 L 5.3 10.2 L 6 8.6 L 4.6 6.7 L 6.7 4.6 L 8.6 6 Z O 12 "
                + "12 2.8",  // settings
        "M 4.5 3.8 L 9 7.3 L 15 7.3 L 19.5 3.8 L 20 12.6 L 12 20.4 L 4 12.6 Z M 8.4 12 L 10 13.1 M 15.6 12 L 14 13.1",  // Inari
        "O 12 8 3.8 M 4.5 20 C 4.5 16 7.8 14 12 14 C 16.2 14 19.5 16 19.5 20",  // person
        "M 12 20 C 7.5 16.6 3.5 13.3 3.5 9 C 3.5 4 9.6 2.9 12 7.2 C 14.4 2.9 20.5 4 20.5 9 C 20.5 13.3 16.5 16.6 12 20 Z",  // love
        "M 4.5 11 L 12 4.5 L 19.5 11 L 19.5 19.5 L 14.5 19.5 L 14.5 14 L 9.5 14 L 9.5 19.5 L 4.5 19.5 Z",  // family
        "O 9 8.5 3.4 M 2.8 19.5 C 2.8 16 5.4 14.6 9 14.6 C 12.6 14.6 15.2 16 15.2 19.5 M 15.4 5.4 C 19.4 5.4 19.4 11.6 15.4 11.6 "
                + "M 18 15 C 20 15.7 21.2 17 21.2 19.5",  // friends
        "R 3.5 7.5 20.5 19.5 2.8 M 8.5 7.5 L 8.5 4.5 L 15.5 4.5 L 15.5 7.5 M 3.5 12.5 L 20.5 12.5",  // work
        "M 4 4.5 L 12 4 L 20 12 L 12.4 19.6 L 4.4 11.6 Z M 8 8 L 8.1 8.1",  // a circle of one's own
        "M 20 4 C 15 6.5 11.5 10 9.6 13.2 L 11.6 15.2 C 14.6 13 17.6 9.4 20 4 M 9.6 13.2 C 6 12.8 6.4 17.4 3.5 18.6 C 7 20.6 11.8 19.4 "
                + "11.6 15.2",  // customize
        "M 6.5 9.5 L 12 15 L 17.5 9.5",  // open
        "M 4.5 19.5 L 5.4 15.4 L 15.9 4.9 L 19.1 8.1 L 8.6 18.6 Z M 13.4 7.4 L 16.6 10.6"};  // edit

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
