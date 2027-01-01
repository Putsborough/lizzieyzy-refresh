package featurecat.lizzie.ui.command;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.lang.reflect.InvocationTargetException;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JMenuBar;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Searchable command palette for the original LizzieYzy menu bar.
 *
 * <p>The palette is a standalone Swing overlay in the {@code featurecat.lizzie.ui.command}
 * package. It does not modify any existing source or game state; it only reads the live
 * {@link JMenuBar}, offers search over every leaf command (title, path, tooltip, original
 * shortcut, curated keywords), and runs the chosen original {@link javax.swing.JMenuItem} with
 * {@code doClick(0)} so all handlers, check-box toggles, radio groups, enabled states and their
 * side effects behave exactly as a menu click.
 *
 * <h3>Integration</h3>
 *
 * <pre>{@code
 * // after the original JMenuBar has been created and attached:
 * CommandPalette.install(frame, menuBar);
 * }</pre>
 *
 * <p>That is the only required call. It binds {@code Ctrl+K} on the frame root pane and remembers
 * the menu bar for {@link #showPalette(JFrame)}. The index is rebuilt from the live menu bar on
 * every open, so dynamic engine menus, recent files, engine-game runtime items and visibility
 * changes are reflected automatically. {@code install} is idempotent and may be called from the
 * event dispatch thread or during frame construction; menu mutations run on the EDT via
 * {@code invokeAndWait} when needed.
 *
 * <p>Optional API: {@link #showPalette(JFrame, JMenuBar)} / {@link #showPalette(Window, JMenuBar)}
 * open the palette directly (for example from a toolbar button), {@link #uninstall(JFrame)}
 * removes the {@code Ctrl+K} binding, and {@link #isInstalled(JFrame)} reports whether the
 * binding is present. {@code showPalette} returns the modeless {@link JDialog} instance so tests
 * or integration code can dispose it; the palette is owned by the frame and auto-closes on Esc,
 * a mouse click outside, or when the selected command runs.
 *
 * <p>Threading: all UI work is marshalled to the EDT. If {@code showPalette} is called from
 * another thread it blocks until the dialog is shown and returns it.
 */
public final class CommandPalette {
  private CommandPalette() {}

  /** The root-pane accelerator installed by {@link #install(JFrame, JMenuBar)}. */
  public static final KeyStroke SHOW_SHORTCUT =
      KeyStroke.getKeyStroke(KeyEvent.VK_K, InputEvent.CTRL_DOWN_MASK);

  private static final String CLIENT_PROPERTY_MENU_BAR =
      "featurecat.lizzie.ui.command.menuBar";
  private static final String ACTION_SHOW = "featurecat.lizzie.ui.command.show";

  /** Only accessed on the EDT. */
  private static CommandPaletteDialog active;

  /**
   * Binds {@code Ctrl+K} on the frame root pane and remembers {@code menuBar} for future calls.
   * This changes no menu item, handler, config or game state. Safe to call repeatedly; installing
   * again replaces the previous binding and menu-bar reference.
   *
   * @throws IllegalArgumentException if {@code owner} or {@code menuBar} is null
   */
  public static void install(final JFrame owner, final JMenuBar menuBar) {
    if (owner == null) throw new IllegalArgumentException("owner must not be null");
    if (menuBar == null) throw new IllegalArgumentException("menuBar must not be null");
    runOnEdtAndWait(
        new Runnable() {
          @Override
          public void run() {
            final JRootPane root = owner.getRootPane();
            root.putClientProperty(CLIENT_PROPERTY_MENU_BAR, menuBar);
            root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(SHOW_SHORTCUT, ACTION_SHOW);
            root.getActionMap()
                .put(
                    ACTION_SHOW,
                    new AbstractAction() {
                      private static final long serialVersionUID = 1L;

                      @Override
                      public void actionPerformed(ActionEvent event) {
                        showPalette(owner, menuBar);
                      }
                    });
          }
        });
  }

  /**
   * Removes the {@code Ctrl+K} binding and stored menu-bar reference added by {@link #install}.
   * No other root-pane binding is touched. If this owner's palette is currently open it is closed.
   */
  public static void uninstall(final JFrame owner) {
    if (owner == null) return;
    runOnEdtAndWait(
        new Runnable() {
          @Override
          public void run() {
            JRootPane root = owner.getRootPane();
            root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).remove(SHOW_SHORTCUT);
            root.getActionMap().remove(ACTION_SHOW);
            root.putClientProperty(CLIENT_PROPERTY_MENU_BAR, null);
            if (active != null && active.isOwnedBy(owner)) {
              active.closePalette(false);
            }
          }
        });
  }

  /** True when this frame currently has the palette's {@code Ctrl+K} action installed. */
  public static boolean isInstalled(final JFrame owner) {
    if (owner == null) return false;
    final boolean[] installed = new boolean[1];
    runOnEdtAndWait(
        new Runnable() {
          @Override
          public void run() {
            JRootPane root = owner.getRootPane();
            installed[0] = root != null && root.getActionMap().get(ACTION_SHOW) != null;
          }
        });
    return installed[0];
  }

  /**
   * Opens the palette with the menu bar remembered by {@link #install(JFrame, JMenuBar)}. If no
   * menu bar was installed, falls back to {@code owner.getJMenuBar()}.
   *
   * @throws IllegalStateException if neither an installed nor an attached menu bar exists
   */
  public static JDialog showPalette(final JFrame owner) {
    if (owner == null) throw new IllegalArgumentException("owner must not be null");
    final JMenuBar[] bar = new JMenuBar[1];
    runOnEdtAndWait(
        new Runnable() {
          @Override
          public void run() {
            Object stored = owner.getRootPane().getClientProperty(CLIENT_PROPERTY_MENU_BAR);
            if (stored instanceof JMenuBar) bar[0] = (JMenuBar) stored;
            else bar[0] = owner.getJMenuBar();
          }
        });
    if (bar[0] == null) {
      throw new IllegalStateException(
          "No menu bar attached; call CommandPalette.install(frame, menuBar) first");
    }
    return showPalette((Window) owner, bar[0]);
  }

  /** Opens the palette over {@code owner} using the supplied live {@code menuBar}. */
  public static JDialog showPalette(final Window owner, final JMenuBar menuBar) {
    if (menuBar == null) throw new IllegalArgumentException("menuBar must not be null");
    final JDialog[] result = new JDialog[1];
    runOnEdtAndWait(
        new Runnable() {
          @Override
          public void run() {
            result[0] = showPaletteOnEdt(owner, menuBar);
          }
        });
    return result[0];
  }

  /**
   * Convenience overload for callers holding a {@link JFrame}; identical to
   * {@link #showPalette(Window, JMenuBar)}.
   */
  public static JDialog showPalette(final JFrame owner, final JMenuBar menuBar) {
    return showPalette((Window) owner, menuBar);
  }

  private static JDialog showPaletteOnEdt(Window owner, JMenuBar menuBar) {
    if (active != null) {
      CommandPaletteDialog previousPalette = active;
      active = null;
      previousPalette.closePalette(true);
    }
    Component previousFocus =
        KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    if (previousFocus != null && !previousFocus.isShowing()) previousFocus = null;
    CommandPaletteDialog dialog = new CommandPaletteDialog(owner, menuBar, previousFocus);
    active = dialog;
    dialog.open();
    return dialog;
  }

  /** Called by the dialog when its window has been disposed (from any close path). */
  static void dialogClosed(CommandPaletteDialog dialog) {
    if (active == dialog) active = null;
  }

  private static void runOnEdtAndWait(Runnable task) {
    if (SwingUtilities.isEventDispatchThread()) {
      task.run();
      return;
    }
    try {
      SwingUtilities.invokeAndWait(task);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while preparing the command palette", e);
    } catch (InvocationTargetException e) {
      Throwable cause = e.getCause();
      if (cause instanceof RuntimeException) throw (RuntimeException) cause;
      if (cause instanceof Error) throw (Error) cause;
      throw new IllegalStateException(cause);
    }
  }
}
