package featurecat.lizzie.ui.data;

import featurecat.lizzie.Config;
import featurecat.lizzie.Lizzie;
import featurecat.lizzie.analysis.EngineManager;
import featurecat.lizzie.analysis.Leelaz;
import featurecat.lizzie.analysis.MoveData;
import featurecat.lizzie.gui.LizzieFrame;
import featurecat.lizzie.rules.Board;
import featurecat.lizzie.rules.BoardData;
import featurecat.lizzie.rules.BoardHistoryNode;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * Host adapter that turns live Lizzie state (board history / MoveData / Config) into the immutable
 * models consumed by {@link CandidateListPanel} and {@link PositionSummaryBar}. This is the only
 * class in {@code ui.data} that reads Lizzie/Config/EngineManager; the components stay pure.
 *
 * <p>Candidate rules mirror the old main-window table (LizzieFrame.getTableModel + ColorTableCellRenderer):
 * current-node bestMoves (or the previous node's when the engine-game "show previous bestmoves"
 * option is on), the actual next move merged / pinned as played, winrateAlwaysBlack, the old lead
 * formula (komi / genmove branches), winrateAlwaysBlack thresholds from Config, and the next-node
 * winrate/score fallback for the synthetic played row. Position rules mirror drawMoveStatistics:
 * previous-move fallback flagged as provisional, Black/White percentages, previous-move tick,
 * last-move deltas, hero lead/stdev, and legacy colour-engine / engine-game extras in the tooltip.
 */
public final class StudioDataAdapter {
  private StudioDataAdapter() {}

  // ---------------------------------------------------------------- candidates

  /** Builds a candidate snapshot from the current history node. Call on the EDT. */
  public static CandidateListModel buildCandidates(long generation) {
    BoardHistoryNode curNode = Lizzie.board.getHistory().getCurrentHistoryNode();
    BoardData data = curNode.getData();
    boolean toPlayBlack = Lizzie.board.getHistory().isBlacksTurn();

    CandidateListBuilder.Input in = new CandidateListBuilder.Input();
    in.toPlayBlack = toPlayBlack;
    in.winrateAlwaysBlack = Lizzie.config.winrateAlwaysBlack;
    in.showKomi = Lizzie.config.showKataGoScoreLeadWithKomi;
    in.komi = tableKomi();
    in.engineGameGenmove =
        EngineManager.isEngineGame
            && EngineManager.engineGameInfo != null
            && EngineManager.engineGameInfo.isGenmove;
    in.hasScore = hasScoreData(data);
    in.maxRows = 20;
    in.generation = generation;
    in.moveNumber = data.moveNumber;
    in.winLossThresholds =
        new double[] {
          Lizzie.config.winLossThreshold1,
          Lizzie.config.winLossThreshold2,
          Lizzie.config.winLossThreshold3,
          Lizzie.config.winLossThreshold4,
          Lizzie.config.winLossThreshold5
        };
    in.scoreLossThresholds =
        new double[] {
          Lizzie.config.scoreLossThreshold1,
          Lizzie.config.scoreLossThreshold2,
          Lizzie.config.scoreLossThreshold3,
          Lizzie.config.scoreLossThreshold4,
          Lizzie.config.scoreLossThreshold5
        };

    // Same source selection as the old table model (engine game may show the previous move's data).
    List<MoveData> bestMoves = data.bestMoves;
    try {
      if (EngineManager.isEngineGame
          && Lizzie.config.showPreviousBestmovesInEngineGame
          && curNode.previous().isPresent()) {
        List<MoveData> live = Lizzie.leelaz == null ? null : Lizzie.leelaz.getBestMoves();
        if (live != null && !live.isEmpty()) bestMoves = live;
        else bestMoves = curNode.previous().get().getData().bestMoves;
      }
    } catch (Throwable ignored) {
      bestMoves = data.bestMoves;
    }
    in.bestMoves = bestMoves;

    // The actual next move, if the current node has a child with a lastMove: same condition as the
    // old table's "actual" row. next-data winrate/score are passed from the next node's perspective;
    // CandidateListBuilder negates them only when it has to synthesize a pinned row.
    try {
      Optional<BoardHistoryNode> nextOpt = curNode.next();
      if (nextOpt.isPresent()) {
        BoardData nd = nextOpt.get().getData();
        if (nd.lastMove.isPresent()) {
          int[] lm = nd.lastMove.get();
          String name = Board.convertCoordinatesToName(lm[0], lm[1]);
          in.played =
              CandidateListBuilder.PlayedMove.of(
                  name, name != null && name.toLowerCase(Locale.ENGLISH).startsWith("pass"),
                  nd.winrate, nd.scoreMean, nd.getPlayouts());
        }
      }
    } catch (Throwable ignored) {
      // Missing/degenerate next node: no played marker, engine rows still render.
    }

    in.state = candidateState(bestMoves);
    return CandidateListBuilder.build(in);
  }

  /** Error snapshot for the host's try/catch around {@link #buildCandidates(long)}. */
  public static CandidateListModel errorModel(long generation, Throwable error) {
    String detail = error == null ? null : String.valueOf(error.getMessage());
    CandidateListBuilder.Input in = new CandidateListBuilder.Input();
    in.generation = generation;
    in.state = DataState.ERROR;
    in.errorDetail = detail;
    try {
      in.moveNumber = Lizzie.board.getHistory().getCurrentHistoryNode().getData().moveNumber;
      in.toPlayBlack = Lizzie.board.getHistory().isBlacksTurn();
    } catch (Throwable ignored) {
    }
    return CandidateListBuilder.build(in);
  }

  private static DataState candidateState(List<MoveData> bestMoves) {
    boolean hasRows = false;
    if (bestMoves != null) {
      for (MoveData m : bestMoves) {
        if (m != null) {
          hasRows = true;
          break;
        }
      }
    }
    boolean playMode = false;
    try {
      playMode = Lizzie.frame != null && Lizzie.frame.isInPlayMode();
    } catch (Throwable ignored) {
    }
    if (playMode) return DataState.PLAY_MODE;
    // Saved/reviewed analysis is still useful without an engine, so READY wins when rows exist.
    if (hasRows) return DataState.READY;
    Leelaz el = Lizzie.leelaz;
    if (el == null || EngineManager.isEmpty || !el.isLoaded()) return DataState.NO_ENGINE;
    if (el.isPondering()) return DataState.ANALYZING;
    return DataState.NO_DATA;
  }

  private static boolean hasScoreData(BoardData data) {
    try {
      if (data != null && (data.isKataData || data.isSaiData)) return true;
      Leelaz el = Lizzie.leelaz;
      if (el == null) return false;
      if (el.isKatago && !EngineManager.isEmpty) return true;
      return el.isSai && !EngineManager.isEmpty;
    } catch (Throwable ignored) {
      return false;
    }
  }

  private static double tableKomi() {
    try {
      return Lizzie.board.getHistory().getGameInfo().getKomi();
    } catch (Throwable ignored) {
      return 0.0;
    }
  }

  // ---------------------------------------------------------------- position summary

  /** Builds the hero-strip snapshot from the old drawMoveStatistics inputs. Call on the EDT. */
  public static PositionSummary buildSummary() {
    try {
      BoardHistoryNode curNode = Lizzie.board.getHistory().getCurrentHistoryNode();
      BoardData curData = curNode.getData();
      boolean toPlayBlack = Lizzie.board.getHistory().isBlacksTurn();
      int historyMoveNo = Lizzie.board.getHistory().getMoveNumber();

      Optional<BoardHistoryNode> previous = curNode.previous();
      boolean engineGame = EngineManager.isEngineGame && Lizzie.engineManager.engineGameInfo != null;
      boolean playingHuman =
          Lizzie.frame != null
              && (Lizzie.frame.isPlayingAgainstLeelaz || Lizzie.frame.isAnaPlayingAgainstLeelaz);
      // Same previous/current selection as drawMoveStatistics (LizzieFrame.java:5955-5964).
      if (engineGame && historyMoveNo > 3) {
        Optional<BoardHistoryNode> p1 = curNode.previous();
        if (p1.isPresent() && p1.get().previous().isPresent()) previous = p1.get().previous();
      } else if (playingHuman && toPlayBlack == Lizzie.frame.playerIsBlack && previous.isPresent()) {
        Optional<BoardHistoryNode> prevPrev = previous.get().previous();
        if (prevPrev.isPresent()) {
          curData = previous.get().getData();
          previous = prevPrev;
        }
      }

      double lastWR = 50;
      double lastScore = 0;
      boolean validLast = false;
      double previousBlackWR = Double.NaN;
      if (previous.isPresent()) {
        BoardData pd = previous.get().getData();
        if (pd.getPlayouts() > 0) {
          lastWR = pd.winrate;
          lastScore = pd.scoreMean;
          validLast = true;
          previousBlackWR = pd.blackToPlay ? pd.winrate : 100 - pd.winrate;
        } else if (previous.get().previous().isPresent()) {
          BoardData ppd = previous.get().previous().get().getData();
          if (ppd.getPlayouts() > 0) {
            lastWR = 100 - ppd.winrate;
            lastScore = -ppd.scoreMean;
            validLast = true;
          }
        }
      }
      if (engineGame && historyMoveNo > 3) lastWR = 100 - lastWR;

      double curWR = curData.winrate;
      double curScore = curData.scoreMean;
      boolean validCur = curData.getPlayouts() > 0;
      boolean available = validCur || validLast;
      boolean provisional = !validCur && validLast;
      if (!validCur) {
        curWR = 100 - lastWR;
        curScore = -lastScore;
      }

      double blackWR = Double.NaN;
      double whiteWR = Double.NaN;
      if (available) {
        blackWR = curData.blackToPlay ? curWR : 100 - curWR;
        whiteWR = 100 - blackWR;
      }

      boolean deltaAvailable = validCur && validLast;
      double deltaWR = deltaAvailable ? 100 - lastWR - curWR : Double.NaN;
      double deltaLead = deltaAvailable ? (-lastScore) - curScore : Double.NaN;

      double lead = Double.NaN;
      double stdev = Double.NaN;
      String extra = null;
      try {
        Leelaz el = Lizzie.leelaz;
        boolean isKataStyle = false;
        if (el != null) {
          isKataStyle =
              curData.isKataData
                  || curData.isSaiData
                  || (el.isKatago && !EngineManager.isEmpty)
                  || (engineGame && engineListHasKata());
        }
        if (curData.isKataData
            || curData.isSaiData
            || (el != null && (el.isKatago || el.isSai) && !EngineManager.isEmpty)
            || (engineGame && engineListHasKata())) {
          isKataStyle = true;
        }
        if (isKataStyle && curData.bestMoves != null && !curData.bestMoves.isEmpty()) {
          double score = curData.bestMoves.get(0).scoreMean;
          if (Lizzie.config.showKataGoScoreLeadWithKomi) {
            score = curData.blackToPlay ? score + curData.getKomi() : -score + curData.getKomi();
          } else if (!curData.blackToPlay) {
            score = -score;
          }
          lead = score;
        }
        if ((Lizzie.config.isThinkingMode() || Lizzie.config.isFourSubMode())
            && DataFormatting.finite(curData.scoreStdev)) {
          stdev = curData.scoreStdev;
        }
        if (el != null && el.isColorEngine) {
          extra =
              rb("LizzieFrame.scoreStdev")
                  + el.stage
                  + " "
                  + rb("LizzieFrame.komi")
                  + el.komi;
        }
      } catch (Throwable ignored) {
        // Score-lead extras are optional; the winrate hero still renders.
      }

      String lastMoveLabel = null;
      int lastMoveNo = 0;
      try {
        BoardHistoryNode n = Lizzie.board.getHistory().getCurrentHistoryNode();
        if (n.getData().lastMove.isPresent()) {
          int[] lm = n.getData().lastMove.get();
          lastMoveLabel = Board.convertCoordinatesToName(lm[0], lm[1]);
        }
        lastMoveNo = n.getData().lastMoveMatchCandidteNo;
      } catch (Throwable ignored) {
      }

      return PositionSummary.builder()
          .provisional(provisional)
          .blackWinrate(blackWR)
          .whiteWinrate(whiteWR)
          .previousBlackWinrate(previousBlackWR)
          .lead(lead)
          .stdev(stdev)
          .deltaAvailable(deltaAvailable)
          .deltaWinratePp(deltaWR)
          .deltaLead(deltaLead)
          .moveNumber(curNode.getData().moveNumber)
          .blackToPlay(toPlayBlack)
          .extra(extra)
          .lastMoveLabel(lastMoveLabel)
          .lastMoveCandidateNo(lastMoveNo)
          .build();
    } catch (Throwable ignored) {
      return PositionSummary.waiting(safeMoveNumber(), safeToPlayBlack());
    }
  }

  // ---------------------------------------------------------------- winrate / lead chart

  /**
   * Builds the Black-perspective winrate + lead series for the active history branch (current node →
   * end of its branch, back to the root), mirroring the old {@code WinrateGraph} traversal but with
   * one anchored perspective:
   *
   * <ul>
   *   <li>{@code blackWinrate = blackToPlay ? winrate : 100 - winrate};</li>
   *   <li>{@code blackLead = blackToPlay ? scoreMean : -scoreMean} (raw, no komi, like the old
   *       graph's scoreMean mapping, but normalised to Black instead of side-to-move);</li>
   *   <li>nodes with {@code playouts == 0} are carried as dotted "not analyzed" points;</li>
   *   <li>state: PLAY_MODE when in a game, READY when any analyzed point exists (saved review data
   *       works without an engine), otherwise NO_ENGINE / ANALYZING / NO_DATA;</li>
   *   <li>respects showWinrateLine / showScoreLeadLine / showMouseOverWinrateGraph /
   *       {@code winrateGraph.mode == 1} (hover disabled) and theme series colours.</li>
   * </ul>
   */
  public static WinrateChartModel buildChartModel() {
    try {
      BoardHistoryNode curNode = Lizzie.board.getHistory().getCurrentHistoryNode();
      int currentMove = curNode.getData().moveNumber;

      // Same branch selection as WinrateGraph: follow next() from the current node to the branch end.
      BoardHistoryNode end = curNode;
      int guard = 0;
      while (end.next().isPresent() && guard++ < 4000) end = end.next().get();
      int lastMoveNumber = Math.max(0, end.getData().moveNumber);

      ArrayList<BoardHistoryNode> chain = new ArrayList<BoardHistoryNode>();
      BoardHistoryNode n = end;
      int backGuard = 0;
      while (n != null && backGuard++ < 5000) {
        chain.add(n);
        if (!n.previous().isPresent()) break;
        n = n.previous().get();
      }
      Collections.reverse(chain);
      HashMap<Integer, BoardHistoryNode> byMove = new HashMap<Integer, BoardHistoryNode>();
      for (int i = 0; i < chain.size(); i++) {
        BoardHistoryNode node = chain.get(i);
        int mn = node.getData().moveNumber;
        if (mn >= 1) byMove.put(Integer.valueOf(mn), node);
      }

      ArrayList<WinrateChartPoint> points = new ArrayList<WinrateChartPoint>(lastMoveNumber);
      double carriedWR = 50.0;
      boolean hasWr = false;
      boolean hasLead = false;
      double maxAbsLead = 0.0;
      for (int m = 1; m <= lastMoveNumber; m++) {
        BoardHistoryNode node = byMove.get(Integer.valueOf(m));
        BoardData d = node == null ? null : node.getData();
        boolean analyzed =
            d != null && d.getPlayouts() > 0 && DataFormatting.finite(d.winrate);
        if (analyzed) {
          double bwr = d.blackToPlay ? d.winrate : 100.0 - d.winrate;
          double blead =
              DataFormatting.finite(d.scoreMean)
                  ? (d.blackToPlay ? d.scoreMean : -d.scoreMean)
                  : Double.NaN;
          points.add(WinrateChartPoint.analyzed(m, bwr, blead));
          carriedWR = bwr;
          hasWr = true;
          if (DataFormatting.finite(blead)) {
            hasLead = true;
            double a = Math.abs(blead);
            if (a > maxAbsLead) maxAbsLead = a;
          }
        } else {
          points.add(new WinrateChartPoint(m, carriedWR, Double.NaN, false));
        }
      }

      boolean playMode = false;
      try {
        playMode = Lizzie.frame != null && Lizzie.frame.isInPlayMode();
      } catch (Throwable ignored) {
      }
      DataState state;
      if (playMode) {
        state = DataState.PLAY_MODE;
      } else if (hasWr) {
        state = DataState.READY;
      } else if (Lizzie.leelaz == null || EngineManager.isEmpty || !Lizzie.leelaz.isLoaded()) {
        state = DataState.NO_ENGINE;
      } else if (Lizzie.leelaz.isPondering()) {
        state = DataState.ANALYZING;
      } else {
        state = DataState.NO_DATA;
      }

      boolean showWr = true;
      boolean showLead = true;
      boolean hoverEnabled = true;
      double initialMaxLead = 15.0;
      Color wrColor = null;
      Color leadColor = null;
      try {
        showWr = Lizzie.config.showWinrateLine;
        showLead = Lizzie.config.showScoreLeadLine;
        hoverEnabled = Lizzie.config.showMouseOverWinrateGraph;
        initialMaxLead = Lizzie.config.initialMaxScoreLead;
        wrColor = Lizzie.config.winrateLineColor;
        leadColor = Lizzie.config.scoreMeanLineColor;
        if (LizzieFrame.winrateGraph != null && LizzieFrame.winrateGraph.mode == 1) {
          hoverEnabled = false;
        }
      } catch (Throwable ignored) {
      }

      double maxLead = Math.max(1.0, Math.max(initialMaxLead, maxAbsLead));
      return WinrateChartModel.builder()
          .points(points)
          .lastMoveNumber(lastMoveNumber)
          // Adaptive x scale: spread short review games across the plot; full length for real games.
          .maxIndex(Math.max(1, lastMoveNumber - 1))
          .currentMove(Math.max(0, Math.min(currentMove, lastMoveNumber)))
          .state(state)
          .hasWinrate(hasWr)
          .hasLead(hasLead)
          .showWinrateLine(showWr)
          .showLeadLine(showLead)
          .hoverEnabled(hoverEnabled)
          .maxLead(maxLead)
          .winrateColor(wrColor)
          .leadColor(leadColor)
          .build();
    } catch (Throwable t) {
      return WinrateChartModel.builder()
          .state(DataState.ERROR)
          .errorDetail(t == null ? null : String.valueOf(t.getMessage()))
          .hoverEnabled(false)
          .build();
    }
  }

  private static boolean engineListHasKata() {
    try {
      if (Lizzie.engineManager == null || Lizzie.engineManager.engineList == null) return false;
      int bi = EngineManager.engineGameInfo.blackEngineIndex;
      int wi = EngineManager.engineGameInfo.whiteEngineIndex;
      List<Leelaz> engines = Lizzie.engineManager.engineList;
      return (bi >= 0 && bi < engines.size() && engines.get(bi).isKatago)
          || (wi >= 0 && wi < engines.size() && engines.get(wi).isKatago);
    } catch (Throwable ignored) {
      return false;
    }
  }

  private static int safeMoveNumber() {
    try {
      return Lizzie.board.getHistory().getCurrentHistoryNode().getData().moveNumber;
    } catch (Throwable ignored) {
      return 0;
    }
  }

  private static boolean safeToPlayBlack() {
    try {
      return Lizzie.board.getHistory().isBlacksTurn();
    } catch (Throwable ignored) {
      return true;
    }
  }

  private static String rb(String key) {
    try {
      String s = Lizzie.resourceBundle.getString(key);
      return s == null ? "" : s;
    } catch (Throwable ignored) {
      return "";
    }
  }

  // ---------------------------------------------------------------- strings

  /**
   * Maps DataStrings to the application's resource bundle. New phrases use {@code DataUI.*} keys when
   * present (the 7 l10n bundles do not yet contain them); common labels reuse existing keys
   * (Black/White, pts, last move, actual, visits, lead); otherwise Chinese bundles get a sensible
   * Chinese fallback and other locales fall back to the English defaults. This lets the Studio
   * integration ship before the new keys are translated.
   */
  public static DataStrings strings(ResourceBundle rb) {
    DataStrings s = DataStrings.english();
    boolean zh = false;
    try {
      Locale loc = rb == null ? null : rb.getLocale();
      zh = loc != null && "zh".equalsIgnoreCase(loc.getLanguage());
    } catch (Throwable ignored) {
    }

    s.candidatesTitle = pick(rb, null, "DataUI.candidates.title", zh ? "\u5019\u9009\u7740\u6cd5" : "Candidates");
    s.candidatesOverline = pick(rb, null, "DataUI.candidates.overline", "CANDIDATES");
    s.movesUnit = pick(rb, null, "DataUI.candidates.moves", zh ? "\u624b" : "moves");
    s.visitsUnit = pick(rb, "AnalysisFrame.column5", "DataUI.candidates.visits", zh ? "\u8ba1\u7b97" : "visits");
    s.bestBadge = pick(rb, null, "DataUI.candidates.best", zh ? "\u6700\u4f73" : "BEST");
    String actual = pick(rb, "AnalysisFrame.actual", "DataUI.candidates.played", zh ? "\u5b9e\u9645" : "PLAYED");
    s.playedBadge = zh ? actual : actual.toUpperCase(Locale.ENGLISH);

    s.stateAnalyzing = pick(rb, null, "DataUI.candidates.analyzing", zh ? "\u6b63\u5728\u5206\u6790\u2026" : "Analyzing\u2026");
    s.stateAnalyzingHint = pick(rb, null, "DataUI.candidates.analyzingHint", zh ? "\u9996\u6279\u8ba1\u7b97\u5b8c\u6210\u540e\u663e\u793a\u5019\u9009" : "The first candidates appear after the first visits");
    s.stateNoEngine = pick(rb, null, "DataUI.candidates.noEngine", zh ? "\u5c1a\u672a\u8fde\u63a5\u5f15\u64ce" : "No engine connected");
    s.stateNoEngineHint = pick(rb, null, "DataUI.candidates.noEngineHint", zh ? "\u542f\u52a8\u5f15\u64ce\u540e\uff0c\u5019\u9009\u7740\u6cd5\u4f1a\u663e\u793a\u5728\u8fd9\u91cc" : "Start an engine and candidate moves will appear here");
    s.stateEmpty = pick(rb, null, "DataUI.candidates.empty", zh ? "\u6b64\u5c40\u9762\u6682\u65e0\u5019\u9009\u7740\u6cd5" : "No candidates for this position");
    s.stateEmptyHint = pick(rb, null, "DataUI.candidates.emptyHint", zh ? "\u5f00\u59cb\u5206\u6790\u540e\u5c06\u5728\u6b64\u5217\u51fa\u63a8\u8350\u7740\u6cd5" : "Start analysis to list recommended moves");
    s.statePlayMode = pick(rb, null, "DataUI.candidates.playMode", zh ? "\u5bf9\u5f08\u8fdb\u884c\u4e2d" : "Game in progress");
    s.statePlayModeHint = pick(rb, null, "DataUI.candidates.playModeHint", zh ? "\u5207\u6362\u56de\u5206\u6790\u6a21\u5f0f\u67e5\u770b\u5019\u9009\u7740\u6cd5" : "Switch back to analysis mode to see candidates");
    s.stateError = pick(rb, null, "DataUI.candidates.error", zh ? "\u5019\u9009\u6570\u636e\u8bfb\u53d6\u5931\u8d25" : "Could not read candidate data");
    s.stateErrorHint = pick(rb, null, "DataUI.candidates.errorHint", zh ? "\u8bf7\u68c0\u67e5\u5f15\u64ce\u65e5\u5fd7\u540e\u91cd\u8bd5" : "Check the engine log and try again");
    s.stale = pick(rb, null, "DataUI.stale", zh ? "\u6570\u636e\u66f4\u65b0\u4e2d\u2026" : "Updating\u2026");

    s.positionOverline = pick(rb, null, "DataUI.hero.overline", zh ? "\u5c40\u9762" : "POSITION");
    s.blackLabel = pick(rb, "Movelistframe.minTableColumnBlack", "DataUI.hero.black", zh ? "\u9ed1" : "Black");
    s.whiteLabel = pick(rb, "Movelistframe.minTableColumnWhite", "DataUI.hero.white", zh ? "\u767d" : "White");
    s.toPlayBlack = pick(rb, null, "DataUI.hero.blackToPlay", zh ? "\u9ed1\u65b9\u884c\u68cb" : "Black to play");
    s.toPlayWhite = pick(rb, null, "DataUI.hero.whiteToPlay", zh ? "\u767d\u65b9\u884c\u68cb" : "White to play");
    s.movePrefix = pick(rb, null, "DataUI.hero.movePrefix", zh ? "\u7b2c" : "Move");
    s.moveSuffix = pick(rb, null, "DataUI.hero.moveSuffix", zh ? "\u624b" : "");
    s.lastMoveLabel = pick(rb, "LizzieFrame.display.lastMove", "DataUI.hero.lastMove", zh ? "\u6700\u540e\u4e00\u624b" : "Last move");
    // Existing Chinese key says "黑领先:" (black leads), which reads wrong when White leads, so use a
    // neutral "领先" fallback for Chinese until DataUI.hero.lead is translated in the bundles.
    String lead = str(rb, "DataUI.hero.lead");
    if (lead == null) {
      if (zh) {
        lead = "\u9886\u5148";
      } else {
        lead = str(rb, "LizzieFrame.scoreLeadJustScore");
        if (lead == null) lead = "Lead";
        while (lead.endsWith(":") || lead.endsWith("\uff1a")) lead = lead.substring(0, lead.length() - 1).trim();
      }
    }
    lead = lead == null ? "" : lead.trim();
    while (lead.endsWith(":") || lead.endsWith("\uff1a")) lead = lead.substring(0, lead.length() - 1).trim();
    s.leadLabel = lead.isEmpty() ? (zh ? "\u9886\u5148" : "Lead") : lead;
    s.provisional = pick(rb, null, "DataUI.hero.provisional", zh ? "\u6cbf\u7528\u4e0a\u4e00\u624b" : "Previous move");
    s.waiting = pick(rb, null, "DataUI.hero.waiting", zh ? "\u7b49\u5f85\u5206\u6790" : "Waiting for analysis");
    s.percentUnit = pick(rb, null, "DataUI.hero.percentUnit", "%");
    s.pointsUnit = pick(rb, "LizzieFrame.pts", "DataUI.hero.pointsUnit", zh ? "\u76ee" : "pts");

    s.chartWinrateLegend = pick(rb, null, "DataUI.chart.winrateLegend", zh ? "\u9ed1\u80dc\u7387" : "Black winrate");
    s.chartLeadLegend = pick(rb, null, "DataUI.chart.leadLegend", zh ? "\u9886\u5148" : "Lead");
    s.chartNoData = pick(rb, null, "DataUI.chart.noData", zh ? "\u5c1a\u65e0\u5206\u6790\u6570\u636e" : "No analysis data yet");
    s.chartAnalyzing = pick(rb, null, "DataUI.chart.analyzing", zh ? "\u6b63\u5728\u5206\u6790\u2026" : "Analyzing\u2026");
    s.chartNoEngine = pick(rb, null, "DataUI.chart.noEngine", zh ? "\u5c1a\u672a\u8fde\u63a5\u5f15\u64ce" : "No engine connected");
    s.chartNoEngineHint = pick(rb, null, "DataUI.chart.noEngineHint", zh ? "\u542f\u52a8\u5f15\u64ce\u540e\u663e\u793a\u80dc\u7387\u66f2\u7ebf" : "Start an engine to see the winrate curve");
    s.chartPlayMode = pick(rb, null, "DataUI.chart.playMode", zh ? "\u5bf9\u5f08\u8fdb\u884c\u4e2d" : "Game in progress");
    s.chartPlayModeHint =
        pick(rb, null, "DataUI.chart.playModeHint", zh ? "\u5207\u6362\u56de\u5206\u6790\u6a21\u5f0f\u67e5\u770b\u80dc\u7387\u66f2\u7ebf" : "Switch back to analysis mode to see the winrate curve");
    s.chartError = pick(rb, null, "DataUI.chart.error", zh ? "\u80dc\u7387\u5386\u53f2\u8bfb\u53d6\u5931\u8d25" : "Could not read the winrate history");
    s.chartTooSmall = pick(rb, null, "DataUI.chart.tooSmall", zh ? "\u56fe\u8868\u8fc7\u5c0f" : "Chart too small");
    s.chartUnanalyzed = pick(rb, null, "DataUI.chart.unanalyzed", zh ? "\u672a\u5206\u6790" : "Not analyzed");

    s.variationTitle = pick(rb, null, "DataUI.variation.title", zh ? "\u68cb\u8c31" : "Variations");
    s.variationEmpty = pick(rb, null, "DataUI.variation.empty", zh ? "\u5c1a\u65e0\u68cb\u8c31" : "No moves yet");
    s.variationError = pick(rb, null, "DataUI.variation.error", zh ? "\u68cb\u8c31\u6811\u6682\u65f6\u65e0\u6cd5\u663e\u793a" : "Game tree is unavailable");
    s.variationRoot = pick(rb, null, "DataUI.variation.root", zh ? "\u8d77\u70b9" : "Start");
    s.variationBranchesUnit = pick(rb, null, "DataUI.variation.branches", zh ? "\u5206\u652f" : "branches");
    s.variationHiddenHint = pick(rb, null, "DataUI.variation.hiddenHint", zh ? "\u53e6\u6709" : "More");
    return s;
  }

  private static String pick(ResourceBundle rb, String existingKey, String newKey, String fallback) {
    String v = str(rb, newKey);
    if (v != null) return v;
    if (existingKey != null) {
      v = str(rb, existingKey);
      if (v != null) return v;
    }
    return fallback;
  }

  private static String str(ResourceBundle rb, String key) {
    if (rb == null || key == null) return null;
    try {
      if (rb.containsKey(key)) {
        String v = rb.getString(key);
        if (v != null && !v.trim().isEmpty()) return v.trim();
      }
    } catch (Throwable ignored) {
    }
    return null;
  }
}
