package featurecat.lizzie.ui.data;

import featurecat.lizzie.analysis.MoveData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Builds an immutable {@link CandidateListModel} from engine {@link MoveData} plus a small context
 * struct supplied by the host. Pure and unit-testable: no Lizzie/Config/Board access happens here,
 * and the input {@code MoveData} objects are never mutated.
 *
 * <p>Data rules follow docs/team/data-ux-spec.md §4.1:
 *
 * <ul>
 *   <li>rows are the top {@code maxRows} bestMoves in engine order, plus at most one synthetic
 *       "played" row pinned first when the actual next move is not in the engine list;
 *   <li>a played move already present in the rows is marked on that single row (never duplicated);
 *   <li>share is computed over all engine bestMoves (synthetic rows excluded);
 *   <li>winrate/lead/verdict formulas mirror the old table renderer and are documented inline;
 *   <li>the state is supplied by the host (READY / ANALYZING / NO_ENGINE / NO_DATA / PLAY_MODE /
 *       ERROR); a null state is inferred as READY when candidates exist, otherwise NO_DATA.
 * </ul>
 */
public final class CandidateListBuilder {
  private CandidateListBuilder() {}

  /** Host-supplied context for one build. */
  public static final class Input {
    /** Engine candidates in engine order; may be null/empty. */
    public List<MoveData> bestMoves;

    /** The actual next move (if any), with its next-node values, for the played marker. */
    public PlayedMove played;

    /** Host-decided state; null → inferred. */
    public DataState state;

    public boolean toPlayBlack = true;
    public boolean winrateAlwaysBlack = false;
    public boolean hasScore = false;
    /** old table "showKataGoScoreLeadWithKomi". */
    public boolean showKomi = false;
    public double komi = 0.0;
    /** old table/engine-game genmove score branch. */
    public boolean engineGameGenmove = false;
    public int maxRows = 20;
    public long generation = 0L;
    public int moveNumber = 0;
    public boolean stale = false;
    public String errorDetail = null;
    public double[] winLossThresholds = Verdicts.DEFAULT_WIN_LOSS;
    public double[] scoreLossThresholds = Verdicts.DEFAULT_SCORE_LOSS;

    public static Input of(List<MoveData> bestMoves, boolean toPlayBlack) {
      Input in = new Input();
      in.bestMoves = bestMoves;
      in.toPlayBlack = toPlayBlack;
      return in;
    }
  }

  /**
   * The actual next move. {@code nextWinrate} / {@code nextScoreMean} are the NEXT node's values
   * (from the opponent's point of view); the builder negates them when creating a synthetic row, as
   * the original table did. When the coordinate is already in the engine rows only the coordinate is
   * used for the marker.
   */
  public static final class PlayedMove {
    public String coord;
    public boolean pass;
    public double nextWinrate = Double.NaN;
    public double nextScoreMean = Double.NaN;
    public int nextVisits = 0;
    public List<String> pv;

    public static PlayedMove of(
        String coord, boolean pass, double nextWinrate, double nextScoreMean, int nextVisits) {
      PlayedMove p = new PlayedMove();
      p.coord = coord;
      p.pass = pass;
      p.nextWinrate = nextWinrate;
      p.nextScoreMean = nextScoreMean;
      p.nextVisits = nextVisits;
      return p;
    }
  }

  public static CandidateListModel build(Input in) {
    if (in == null) return CandidateListModel.empty(DataState.NO_DATA, 0, true);

    List<MoveData> list = new ArrayList<MoveData>();
    if (in.bestMoves != null) {
      for (MoveData m : in.bestMoves) {
        if (m != null) list.add(m);
      }
    }

    DataState state = in.state;
    if (state == null) state = list.isEmpty() ? DataState.NO_DATA : DataState.READY;

    CandidateListModel.Builder mb =
        CandidateListModel.builder()
            .generation(in.generation)
            .moveNumber(in.moveNumber)
            .toPlayBlack(in.toPlayBlack)
            .state(state)
            .stale(in.stale)
            .errorDetail(in.errorDetail);

    if (state != DataState.READY) {
      return mb.build();
    }
    if (list.isEmpty()) {
      mb.state(DataState.NO_DATA);
      return mb.build();
    }

    int cap = Math.max(1, in.maxRows);
    int engineRowCount = Math.min(cap, list.size());
    int totalVisits = 0;
    for (MoveData m : list) totalVisits += Math.max(0, m.playouts);

    MoveData best = list.get(0);
    double bestWinrate = best.winrate;
    double bestScore = best.scoreMean;

    String playedCoord = null;
    if (in.played != null) {
      playedCoord =
          in.played.pass ? "pass" : (in.played.coord == null ? null : in.played.coord.trim());
    }
    int playedIndex = -1;
    if (playedCoord != null) {
      for (int i = 0; i < list.size(); i++) {
        String name = normalizeCoord(list.get(i).coordinate);
        if (sameCoord(name, playedCoord)) {
          playedIndex = i;
          break;
        }
      }
    }
    boolean playedInRows = playedIndex >= 0 && playedIndex < engineRowCount;

    List<CandidateView> rows = new ArrayList<CandidateView>(engineRowCount + 1);

    // 1) Synthetic played row: not present in the engine list (or outside the displayed cap).
    if (in.played != null && !playedInRows && DataFormatting.finite(in.played.nextWinrate)) {
      double rawWinrate = 100.0 - in.played.nextWinrate;
      double rawScore = DataFormatting.finite(in.played.nextScoreMean) ? -in.played.nextScoreMean : Double.NaN;
      double wrShown = in.winrateAlwaysBlack && !in.toPlayBlack ? 100.0 - rawWinrate : rawWinrate;
      double leadShown =
          in.hasScore && DataFormatting.finite(rawScore) ? scoreForTable(rawScore, in) : Double.NaN;
      double wrDelta = rawWinrate - bestWinrate;
      double leadDelta = DataFormatting.finite(rawScore) ? rawScore - bestScore : Double.NaN;
      int verdict = Verdicts.band(wrDelta, leadDelta, in.winLossThresholds, in.scoreLossThresholds);
      rows.add(
          CandidateView.builder()
              .rank(0)
              .order(-100)
              .engineIndex(-1)
              .coords(-1, -1)
              .pass(in.played.pass)
              .coord(syntheticCoord(in.played))
              .winrate(rawWinrate)
              .winrateShown(wrShown)
              .visits(Math.max(0, in.played.nextVisits))
              .share(-1.0)
              .leadShown(leadShown)
              .hasScore(in.hasScore)
              .winrateDelta(wrDelta)
              .leadDelta(leadDelta)
              .pv(in.played.pv)
              .best(false)
              .played(true)
              .synthetic(true)
              .verdict(verdict)
              .build());
    }

    // 2) Engine rows, top N in engine order.
    for (int i = 0; i < engineRowCount; i++) {
      MoveData m = list.get(i);
      boolean isPlayed = i == playedIndex;
      boolean isBest = i == 0;
      double wr = m.winrate;
      double wrShown = in.winrateAlwaysBlack && !in.toPlayBlack ? 100.0 - wr : wr;
      double leadShown =
          in.hasScore && DataFormatting.finite(m.scoreMean) ? scoreForTable(m.scoreMean, in) : Double.NaN;
      int visits = Math.max(0, m.playouts);
      double share = totalVisits > 0 ? (double) visits / (double) totalVisits : 0.0;
      if (share < 0) share = 0;
      if (share > 1) share = 1;
      double wrDelta = Double.NaN;
      double leadDelta = Double.NaN;
      int verdict = 0;
      if (isPlayed && !isBest) {
        wrDelta = wr - bestWinrate;
        leadDelta = DataFormatting.finite(m.scoreMean) ? m.scoreMean - bestScore : Double.NaN;
        verdict = Verdicts.band(wrDelta, leadDelta, in.winLossThresholds, in.scoreLossThresholds);
      }
      int rank = m.order >= 0 ? m.order + 1 : i + 1;
      CandidateView.Builder vb =
          CandidateView.builder()
              .rank(rank)
              .order(m.order)
              .engineIndex(i)
              .coords(xFor(m.coordinate), yFor(m.coordinate))
              .pass(isPass(m.coordinate))
              .coord(displayCoord(m.coordinate))
              .winrate(wr)
              .winrateShown(wrShown)
              .visits(visits)
              .share(share)
              .leadShown(leadShown)
              .hasScore(in.hasScore)
              .winrateDelta(wrDelta)
              .leadDelta(leadDelta)
              .pv(copyPv(m.variation))
              .lcb(m.lcb)
              .policy(m.policy)
              .stdev(m.scoreStdev)
              .best(isBest)
              .played(isPlayed)
              .synthetic(false)
              .verdict(verdict);
      rows.add(vb.build());
    }

    mb.rows(rows).totalVisits(totalVisits).engineRowCount(engineRowCount);
    return mb.build();
  }

  /**
   * Original main-table lead formula (LizzieFrame.java:10012-10039). Kept verbatim so candidate
   * numbers match the old build; see spec §14 D2 for the later unification decision.
   */
  static double scoreForTable(double score, Input in) {
    if (in.engineGameGenmove) {
      if (!in.toPlayBlack) {
        if (in.showKomi) score = score + in.komi;
      } else {
        if (in.showKomi) score = score - in.komi;
        if (in.winrateAlwaysBlack) score = -score;
      }
    } else {
      if (in.toPlayBlack) {
        if (in.showKomi) score = score + in.komi;
      } else {
        if (in.showKomi) score = score - in.komi;
        if (in.winrateAlwaysBlack) score = -score;
      }
    }
    return score;
  }

  private static List<String> copyPv(List<String> variation) {
    if (variation == null || variation.isEmpty()) return Collections.emptyList();
    return new ArrayList<String>(variation);
  }

  private static String syntheticCoord(PlayedMove played) {
    if (played.pass) return "Pass";
    if (played.coord == null || played.coord.trim().isEmpty()) return "?";
    return played.coord.trim();
  }

  private static String normalizeCoord(String coordinate) {
    if (coordinate == null) return "";
    String c = coordinate.trim();
    if (c.toLowerCase(Locale.ENGLISH).startsWith("pass")) return "pass";
    return c;
  }

  private static boolean sameCoord(String a, String b) {
    if (a == null || b == null) return false;
    boolean pa = "pass".equals(a);
    boolean pb = "pass".equals(b);
    if (pa || pb) return pa && pb;
    return a.equalsIgnoreCase(b);
  }

  private static boolean isPass(String coordinate) {
    return coordinate != null
        && coordinate.trim().toLowerCase(Locale.ENGLISH).startsWith("pass");
  }

  private static String displayCoord(String coordinate) {
    if (coordinate == null) return "";
    String c = coordinate.trim();
    return isPass(c) ? "Pass" : c;
  }

  /** Board coordinates are optional here (host may fill them); we only parse simple "Q16" names. */
  private static int xFor(String coordinate) {
    return BoardCoord.x(coordinate);
  }

  private static int yFor(String coordinate) {
    return BoardCoord.y(coordinate);
  }

  /** Tiny dependency-free "Q16" → (x, y) parser used only to preserve MoveData coordinate info. */
  static final class BoardCoord {
    private BoardCoord() {}

    static int x(String name) {
      if (name == null || name.length() < 2) return -1;
      char c = Character.toUpperCase(name.charAt(0));
      if (c < 'A' || c > 'T') return -1;
      return c - 'A';
    }

    static int y(String name) {
      if (name == null || name.length() < 2) return -1;
      try {
        return Integer.parseInt(name.substring(1));
      } catch (NumberFormatException e) {
        return -1;
      }
    }
  }
}
