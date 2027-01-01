package featurecat.lizzie.ui.refresh;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowEvent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.Timer;

/**
 * Small, interruptible animations for the refresh edition. Windows use only
 * public Swing/Window APIs; animation is skipped gracefully where translucency
 * is unavailable.
 */
public final class RefreshMotion {
  private static boolean installed = false;

  private RefreshMotion() {}

  public static void install() {
    if (installed) return;
    installed = true;
    if (Boolean.getBoolean("lizzie.refresh.reduceMotion")) return;
    Toolkit.getDefaultToolkit()
        .addAWTEventListener(
            new AWTEventListener() {
              @Override
              public void eventDispatched(AWTEvent event) {
                if (event.getID() == WindowEvent.WINDOW_OPENED) {
                  fadeIn(((WindowEvent) event).getWindow());
                }
              }
            },
            AWTEvent.WINDOW_EVENT_MASK);
  }

  private static void fadeIn(final Window window) {
    if (!(window instanceof JFrame) && !(window instanceof JDialog)) return;
    if (!window.isDisplayable()) return;
    final float targetOpacity;
    try {
      targetOpacity = window.getOpacity();
      if (targetOpacity < 0.999f) return;
      window.setOpacity(0f);
    } catch (Throwable unsupported) {
      return;
    }
    final long started = System.nanoTime();
    final long durationNanos = 210000000L;
    final Timer timer =
        new Timer(
            16,
            new ActionListener() {
              @Override
              public void actionPerformed(ActionEvent event) {
                if (!window.isDisplayable()) {
                  ((Timer) event.getSource()).stop();
                  return;
                }
                double progress = (System.nanoTime() - started) / (double) durationNanos;
                if (progress >= 1.0) {
                  ((Timer) event.getSource()).stop();
                  try {
                    window.setOpacity(targetOpacity);
                  } catch (Throwable ignored) {
                    // window was disposed while fading
                  }
                  return;
                }
                double eased = 1.0 - Math.pow(1.0 - progress, 3.0);
                try {
                  window.setOpacity((float) (eased * targetOpacity));
                } catch (Throwable ignored) {
                  ((Timer) event.getSource()).stop();
                }
              }
            });
    timer.setCoalesce(true);
    timer.start();
  }
}
