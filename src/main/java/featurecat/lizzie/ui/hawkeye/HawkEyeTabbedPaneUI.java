package featurecat.lizzie.ui.hawkeye;

import java.awt.Graphics;
import java.awt.Insets;
import java.awt.Rectangle;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

/**
 * Tabbed-pane UI with the tab strip hidden (zero-height). The content machinery, selected index, change
 * listeners and key behaviour of {@link javax.swing.JTabbedPane} stay intact; a
 * {@link HawkEyeSegmentedBar} placed above the pane drives {@code setSelectedIndex}.
 *
 * <p>Used for the Hawk-Eye top views, bottom chart groups and the nested loss panel. All painting is left
 * to the content components; the surrounding shell owns the dark card background.
 */
public final class HawkEyeTabbedPaneUI extends BasicTabbedPaneUI {

  @Override
  protected int calculateTabAreaHeight(int tabPlacement, int horizRunCount, int maxTabHeight) {
    return 0;
  }

  @Override
  protected int calculateTabAreaWidth(int tabPlacement, int vertRunCount, int maxTabWidth) {
    return 0;
  }

  @Override
  protected Insets getTabAreaInsets(int tabPlacement) {
    return new Insets(0, 0, 0, 0);
  }

  @Override
  protected Insets getContentBorderInsets(int tabPlacement) {
    return new Insets(0, 0, 0, 0);
  }

  @Override
  protected void paintTabArea(Graphics g, int tabPlacement, int selectedIndex) {
    // strip intentionally hidden; external segmented bar is the navigation.
  }

  @Override
  protected void paintTabBackground(
      Graphics g,
      int tabPlacement,
      int tabIndex,
      int x,
      int y,
      int w,
      int h,
      boolean isSelected) {}

  @Override
  protected void paintTabBorder(
      Graphics g,
      int tabPlacement,
      int tabIndex,
      int x,
      int y,
      int w,
      int h,
      boolean isSelected) {}

  @Override
  protected void paintFocusIndicator(
      Graphics g,
      int tabPlacement,
      Rectangle[] rects,
      int tabIndex,
      Rectangle iconRect,
      Rectangle textRect,
      boolean isSelected) {}

  @Override
  protected void paintContentBorder(Graphics g, int tabPlacement, int selectedIndex) {}

  @Override
  protected void paintContentBorderTopEdge(
      Graphics g, int tabPlacement, int selectedIndex, int x, int y, int width, int height) {}

  @Override
  protected void paintContentBorderLeftEdge(
      Graphics g, int tabPlacement, int selectedIndex, int x, int y, int width, int height) {}

  @Override
  protected void paintContentBorderBottomEdge(
      Graphics g, int tabPlacement, int selectedIndex, int x, int y, int width, int height) {}

  @Override
  protected void paintContentBorderRightEdge(
      Graphics g, int tabPlacement, int selectedIndex, int x, int y, int width, int height) {}
}
