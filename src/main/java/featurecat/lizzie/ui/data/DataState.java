package featurecat.lizzie.ui.data;

/**
 * Availability of data for the Jade Ink data panels. The host decides which state applies from
 * engine/history flags; the panel only renders it.
 */
public enum DataState {
  READY,
  ANALYZING,
  NO_ENGINE,
  NO_DATA,
  PLAY_MODE,
  ERROR
}
