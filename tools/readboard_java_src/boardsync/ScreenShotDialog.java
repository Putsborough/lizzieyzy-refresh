package boardsync;

import java.awt.AWTException;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.swing.JDialog;

/**
 * Full-screen region selection for one-time/continuous board recognition.
 *
 * <p>The selection/capture geometry is unchanged from readboard 1.6.2 (the same MouseInfo screen
 * coordinates and the same margin expansion in {@link #close()}); only the overlay visuals and an
 * Esc cancel are new. The board tool reads {@link BoardSyncTool#screenImage},
 * {@code screenImageStartX/Y} and {@code isGettingScreen} exactly as before.
 */
public class ScreenShotDialog
extends JDialog {
    ScreenShotDialog t;
    private int startX;
    private int startY;
    private int capWidth;
    private int capHeight;
    private static final long serialVersionUID = 1L;
    private int orgx;
    private int orgy;
    private int endx;
    private int endy;
    private int orgxMouse;
    private int orgyMouse;
    private int endxMouse;
    private int endyMouse;
    private Dimension screenSize;
    private BufferedImage imageShow;
    private BufferedImage imageOut;
    private Color backGroundColor = new Color(0, 0, 0, 85);

    public ScreenShotDialog() {
        try {
            this.t = new ScreenShotDialog(null){
                private static final long serialVersionUID = 1L;

                @Override
                protected void capture() {
                    super.capture();
                }
            };
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void start() {
        try {
            this.t.open();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void paint(Graphics g) {
        ((Graphics2D)g).setComposite(AlphaComposite.getInstance(2));
        if (this.imageShow != null) {
            g.drawImage(this.imageShow, 0, 0, this);
        }
        this.paintHint(g);
    }

    /** Jade instruction pill drawn above the dimmed desktop; purely decorative to the capture. */
    private void paintHint(Graphics g) {
        try {
            String hint = BoardSyncTool.resourceBundle.getString("ScreenShotDialog.hint");
            if (hint == null || hint.trim().isEmpty()) return;
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setComposite(AlphaComposite.SrcOver);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Font font = UiTheme.font(Font.BOLD, UiTheme.fs(0.5f));
            g2.setFont(font);
            FontMetrics fm = g2.getFontMetrics();
            int padX = 22;
            int padY = 13;
            int w = fm.stringWidth(hint) + padX * 2;
            int h = fm.getHeight() + padY * 2;
            int x = Math.max(16, (this.getWidth() - w) / 2);
            int y = 34;
            RoundRectangle2D.Float pill = new RoundRectangle2D.Float(x, y, w, h, h, h);
            g2.setColor(new Color(9, 19, 31, 238));
            g2.fill(pill);
            g2.setColor(new Color(43, 181, 165, 180));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(pill);
            g2.setColor(new Color(0xEA, 0xF3, 0xF3));
            int baseline = y + (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(hint, x + padX, baseline);
            g2.dispose();
        }
        catch (Throwable ignored) {
            // The hint must never interfere with selecting/capturing the board.
        }
    }

    private void drawSelectArea() {
        if (this.orgx == -1 || this.orgy == -1) {
            return;
        }
        this.imageShow = new BufferedImage(this.getWidth(), this.getHeight(), 2);
        Graphics2D g = (Graphics2D)this.imageShow.getGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int x = Math.min(this.orgx, this.endx);
        int y = Math.min(this.orgy, this.endy);
        int width = Math.abs(this.endx - this.orgx) + 1;
        int height = Math.abs(this.endy - this.orgy) + 1;
        this.startX = Math.min(this.orgxMouse, this.endxMouse);
        this.startY = Math.min(this.orgyMouse, this.endyMouse);
        this.capWidth = width;
        this.capHeight = height;
        g.setBackground(this.backGroundColor);
        g.clearRect(x, y, width, height);
        g.setColor(UiTheme.ACCENT);
        g.setStroke(new BasicStroke(2.4f));
        g.drawRect(x, y, width, height);
        g.setColor(new Color(255, 255, 255, 50));
        g.setStroke(new BasicStroke(1f));
        g.drawRect(x + 3, y + 3, Math.max(0, width - 6), Math.max(0, height - 6));
        this.repaint();
    }

    private void bindSelectAreaListener() {
        this.addMouseListener(new MouseAdapter(){

            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() == 1) {
                    ScreenShotDialog.this.orgx = e.getX();
                    ScreenShotDialog.this.orgy = e.getY();
                    Point point = MouseInfo.getPointerInfo().getLocation();
                    ScreenShotDialog.this.orgxMouse = point.x;
                    ScreenShotDialog.this.orgyMouse = point.y;
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                ScreenShotDialog.this.orgx = -1;
                ScreenShotDialog.this.orgy = -1;
                ScreenShotDialog.this.capture();
            }
        });
        this.addMouseMotionListener(new MouseMotionAdapter(){

            @Override
            public void mouseDragged(MouseEvent e) {
                ScreenShotDialog.this.endx = e.getX();
                ScreenShotDialog.this.endy = e.getY();
                ScreenShotDialog.this.drawSelectArea();
                Point point = MouseInfo.getPointerInfo().getLocation();
                ScreenShotDialog.this.endxMouse = point.x;
                ScreenShotDialog.this.endyMouse = point.y;
            }
        });
        this.addKeyListener(new KeyAdapter(){

            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    BoardSyncTool.isGettingScreen = false;
                    ScreenShotDialog.this.dispose();
                }
            }
        });
    }

    public ScreenShotDialog(JDialog owner) throws Exception {
        super(owner);
    }

    public void open() throws Exception {
        this.bindSelectAreaListener();
        this.screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        this.setDefaultCloseOperation(2);
        this.setUndecorated(true);
        this.setBackground(this.backGroundColor);
        this.setSize(this.screenSize);
        this.setLocation(0, 0);
        this.setFocusableWindowState(true);
        this.setVisible(true);
        this.toFront();
        this.requestFocus();
    }

    protected void close() {
        if (this.capWidth > 0 && this.capHeight > 0) {
            try {
                Robot robot = new Robot();
                this.startX -= this.capWidth / BoardSyncTool.boardWidth;
                this.startY -= this.capWidth / BoardSyncTool.boardHeight;
                this.capWidth += 2 * this.capWidth / BoardSyncTool.boardWidth;
                this.capHeight += 2 * this.capWidth / BoardSyncTool.boardHeight;
                this.imageOut = robot.createScreenCapture(new Rectangle(this.startX, this.startY, this.capWidth, this.capHeight));
            }
            catch (AWTException e) {
                e.printStackTrace();
            }
            BoardSyncTool.screenImage = this.imageOut;
            BoardSyncTool.screenImageStartX = this.startX;
            BoardSyncTool.screenImageStartY = this.startY;
        }
        this.dispose();
        BoardSyncTool.isGettingScreen = false;
    }

    protected void capture() {
        this.close();
    }

    public BufferedImage screenCapture(Dimension screenSize) throws AWTException {
        Robot robot = new Robot();
        return robot.createScreenCapture(new Rectangle(0, 0, screenSize.width, screenSize.height));
    }
}
