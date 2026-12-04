package ma.dentalPro.ui.view.palette.icons;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;

/** Logo DentalPro : tuile bleue arrondie contenant une dent blanche. */
public final class ToothLogoIcon implements Icon {
    private final int size;
    public ToothLogoIcon(int size) { this.size = size; }
    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }
    @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
        var g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new java.awt.GradientPaint(x, y, new Color(52, 152, 219),
                x, y + size, new Color(10, 92, 181)));
        g.fill(new RoundRectangle2D.Double(x, y, size, size, size * .24, size * .24));
        var tooth = new Path2D.Double();
        tooth.moveTo(x + size * .28, y + size * .23);
        tooth.curveTo(x + size * .39, y + size * .12, x + size * .46, y + size * .24, x + size * .5, y + size * .24);
        tooth.curveTo(x + size * .57, y + size * .24, x + size * .65, y + size * .12, x + size * .75, y + size * .23);
        tooth.curveTo(x + size * .88, y + size * .39, x + size * .7, y + size * .55, x + size * .66, y + size * .74);
        tooth.curveTo(x + size * .62, y + size * .91, x + size * .54, y + size * .79, x + size * .5, y + size * .61);
        tooth.curveTo(x + size * .45, y + size * .79, x + size * .38, y + size * .91, x + size * .33, y + size * .74);
        tooth.curveTo(x + size * .29, y + size * .55, x + size * .14, y + size * .39, x + size * .28, y + size * .23);
        tooth.closePath(); g.setColor(Color.WHITE); g.fill(tooth); g.dispose();
    }
}
