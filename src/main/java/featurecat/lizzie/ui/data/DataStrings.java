package featurecat.lizzie.ui.data;

/**
 * Display strings for the Jade Ink data panels. English defaults are built in so the components are
 * usable and testable without the application's ResourceBundle; the host should overwrite them
 * from {@code Lizzie.resourceBundle} (new keys under {@code DataUI.*}) so all 7 locales work. The
 * smoke/preview harness sets Chinese values for the design review screenshot.
 */
public class DataStrings {
  // Candidate list
  public String candidatesTitle = "Candidates";
  public String candidatesOverline = "CANDIDATES";
  public String movesUnit = "moves";
  public String visitsUnit = "visits";
  public String bestBadge = "BEST";
  public String playedBadge = "PLAYED";
  public String stateAnalyzing = "Analyzing\u2026";
  public String stateAnalyzingHint = "The first candidates appear after the first visits";
  public String stateNoEngine = "No engine connected";
  public String stateNoEngineHint = "Start an engine and candidate moves will appear here";
  public String stateEmpty = "No candidates for this position";
  public String stateEmptyHint = "Start analysis to list recommended moves";
  public String statePlayMode = "Game in progress";
  public String statePlayModeHint = "Switch back to analysis mode to see candidates";
  public String stateError = "Could not read candidate data";
  public String stateErrorHint = "Check the engine log and try again";
  public String stale = "Updating\u2026";

  // Position summary
  public String positionOverline = "POSITION";
  public String blackLabel = "Black";
  public String whiteLabel = "White";
  public String toPlayBlack = "Black to play";
  public String toPlayWhite = "White to play";
  public String movePrefix = "Move";
  /** Optional suffix after the move number, e.g. "手" for Chinese "第 42 手". */
  public String moveSuffix = "";
  public String lastMoveLabel = "Last move";
  public String leadLabel = "Lead";
  public String provisional = "Previous move";
  public String provisionalTip = "This position has not been evaluated yet; showing the previous move's winrate and lead";
  public String waiting = "Waiting for analysis";
  public String percentUnit = "%";
  public String pointsUnit = "pts";

  // Winrate / lead chart
  public String chartWinrateLegend = "Black winrate";
  public String chartLeadLegend = "Lead";
  public String chartNoData = "No analysis data yet";
  public String chartAnalyzing = "Analyzing\u2026";
  public String chartNoEngine = "No engine connected";
  public String chartNoEngineHint = "Start an engine to see the winrate curve";
  public String chartPlayMode = "Game in progress";
  public String chartPlayModeHint = "Switch back to analysis mode to see the winrate curve";
  public String chartError = "Could not read the winrate history";
  public String chartTooSmall = "Chart too small";
  public String chartUnanalyzed = "Not analyzed";

  // Variation timeline
  public String variationTitle = "Variations";
  public String variationEmpty = "No moves yet";
  public String variationError = "Game tree is unavailable";
  public String variationRoot = "Start";
  public String variationBranchesUnit = "branches";
  public String variationHiddenHint = "More";

  public static DataStrings english() {
    return new DataStrings();
  }
}
