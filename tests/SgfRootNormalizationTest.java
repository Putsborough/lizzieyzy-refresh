import featurecat.lizzie.analysis.MoveData;
import featurecat.lizzie.rules.BoardData;
import featurecat.lizzie.rules.BoardHistoryList;
import featurecat.lizzie.rules.SGFParser;
import featurecat.lizzie.rules.Stone;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * Regression for task-14: a white-first SGF root on an empty board (no handicap/PL/setup stones)
 * was flipped to white-to-play by BoardHistoryNode.addOrGoto. KataGo then received
 * {@code kata-analyze W} on an empty board (= "Black passed") and correctly answered White ~99.1%
 * / +14 points, which the UI showed as an abnormal initial winrate (Black 0.9%).
 *
 * <p>{@link SGFParser#normalizeWhiteFirstEmptyRoot(BoardHistoryList, boolean)} must restore the
 * standard empty-board starting position (Black to move), clear root-local saved evaluation that
 * belonged to the white-to-play state, and strip auto-generated analysis lines from the root
 * comment — while leaving normal SGFs, explicit PL[W], handicap/setup-stone roots and all later
 * node data / user comments untouched.
 */
public class SgfRootNormalizationTest {
  private static int checks = 0;

  public static void main(String[] args) {
    System.setProperty("java.awt.headless", "true");
    testWhiteFirstEmptyRootNormalized();
    testNormalBlackFirstRootUntouched();
    testExplicitPLWhiteUntouched();
    testHandicapRootUntouched();
    testSetupStonesUntouched();
    testUserCommentPreserved();
    System.out.println("SgfRootNormalizationTest OK: " + checks + " assertions");
  }

  private static void check(boolean c, String msg) {
    checks++;
    if (!c) throw new AssertionError(msg);
  }

  private static MoveData move(String coord, double wr, double score, int visits) {
    MoveData m = new MoveData();
    m.coordinate = coord;
    m.winrate = wr;
    m.scoreMean = score;
    m.playouts = visits;
    m.isKataData = true;
    return m;
  }

  private static final String OLD_ROOT_COMMENT =
      "\u5f15\u64ce\u89c4\u5219: \u4e2d\u56fd\u89c4\u5219\n"
          + "\n"
          + "\u9ed1\u68cb \u80dc\u7387: 0.9% \n"
          + "\u9886\u5148: -13.8  \u4e0d\u786e\u5b9a\u5ea6: 16.2\n"
          + "(TensorRTKata1-40B / 2.6k \u8ba1\u7b97\u91cf)\n"
          + "\u8d34\u76ee: 7.5\n"
          + "\u9ed1\u543b\u5408\u5ea6: 52.5\n"
          + "\u9ed1\u5dee\u5f02\u624b(\u524d10):  24(-1.2%), 54(-0.9%)\n"
          + "\u767d\u543b\u5408\u5ea6: 58.4\n"
          + "\u767d\u5dee\u5f02\u624b(\u524d10):  43(-1.2%), 21(-1.1%)";

  /** Root state produced by a white-first SGF (W[pp] first, root flipped to white-to-play). */
  private static BoardData whiteFirstRootWithSavedAnalysis() {
    BoardData root = BoardData.empty(19, 19);
    root.blackToPlay = false;
    root.winrate = 99.09;
    root.scoreMean = 13.82;
    root.scoreStdev = 16.2;
    root.setPlayouts(964);
    root.isKataData = true;
    root.engineName = "TensorRTKata1-40B";
    root.bestMoves = new ArrayList<MoveData>(Arrays.asList(move("C3", 99.09, 13.82, 163)));
    root.bestMovesOutOfRange = new ArrayList<MoveData>();
    root.comment = OLD_ROOT_COMMENT;
    root.addProperty("KM", "7.5");
    return root;
  }

  private static void testWhiteFirstEmptyRootNormalized() {
    BoardData root = whiteFirstRootWithSavedAnalysis();
    BoardHistoryList history = new BoardHistoryList(root);

    SGFParser.normalizeWhiteFirstEmptyRoot(history, false);

    check(root.blackToPlay, "white-first empty root normalized to Black to play");
    check(root.getPlayouts() == 0, "stale root playouts cleared, got " + root.getPlayouts());
    check(Math.abs(root.winrate - 50.0) < 1e-9, "root winrate neutral 50, got " + root.winrate);
    check(Math.abs(root.scoreMean) < 1e-9, "root scoreMean neutral 0, got " + root.scoreMean);
    check(Math.abs(root.scoreStdev) < 1e-9, "root scoreStdev neutral 0, got " + root.scoreStdev);
    check(root.bestMoves != null && root.bestMoves.isEmpty(), "stale root bestMoves cleared");
    check(root.bestMovesOutOfRange != null && root.bestMovesOutOfRange.isEmpty(), "stale out-of-range moves cleared");
    check(!root.isKataData && !root.isSaiData, "stale analysis flags cleared");
    check(root.engineName == null || root.engineName.isEmpty(), "stale engine name cleared");
    check(!root.playoutsChanged && !root.isChanged, "stale change flags cleared");
    check(root.getPlayouts2() == 0, "second-engine root playouts cleared");
    check(root.bestMoves2 != null && root.bestMoves2.isEmpty(), "second-engine root moves cleared");
    check(!root.isKataData2 && !root.isSaiData2, "second-engine analysis flags cleared");
    check(root.getProperty("KM") != null, "non-analysis properties (KM) kept");
    check("引擎规则: 中国规则".equals(root.comment), "auto-analysis comment lines stripped, rules kept; got: [" + root.comment + "]");
  }

  private static void testNormalBlackFirstRootUntouched() {
    BoardData root = BoardData.empty(19, 19);
    // Normal Black-first game with valid saved review of the standard initial position.
    root.blackToPlay = true;
    root.winrate = 37.6;
    root.scoreMean = -1.0;
    root.setPlayouts(5000);
    root.isKataData = true;
    root.engineName = "TensorRTKata1-40B";
    root.bestMoves = new ArrayList<MoveData>(Arrays.asList(move("Q16", 37.6, -1.0, 900)));
    root.comment = OLD_ROOT_COMMENT;
    BoardHistoryList history = new BoardHistoryList(root);

    SGFParser.normalizeWhiteFirstEmptyRoot(history, false);

    check(root.blackToPlay, "normal Black-first root stays Black to play");
    check(root.getPlayouts() == 5000, "normal root saved playouts preserved");
    check(Math.abs(root.winrate - 37.6) < 1e-9, "normal root saved winrate preserved");
    check(Math.abs(root.scoreMean + 1.0) < 1e-9, "normal root saved scoreMean preserved");
    check(root.isKataData && root.bestMoves.size() == 1, "normal root saved bestMoves preserved");
    check(OLD_ROOT_COMMENT.equals(root.comment), "normal root saved comment preserved");
  }

  private static void testExplicitPLWhiteUntouched() {
    BoardData root = whiteFirstRootWithSavedAnalysis();
    root.addProperty("PL", "W");
    BoardHistoryList history = new BoardHistoryList(root);

    SGFParser.normalizeWhiteFirstEmptyRoot(history, false);

    check(!root.blackToPlay, "explicit PL[W] root stays White to play");
    check(root.getPlayouts() == 964 && Math.abs(root.winrate - 99.09) < 1e-9, "PL[W] saved analysis preserved");
    check(OLD_ROOT_COMMENT.equals(root.comment), "PL[W] comment preserved");
    check(root.bestMoves.size() == 1, "PL[W] bestMoves preserved");
  }

  private static void testHandicapRootUntouched() {
    BoardData root = whiteFirstRootWithSavedAnalysis();
    BoardHistoryList history = new BoardHistoryList(root);
    history.getGameInfo().setHandicap(2);

    SGFParser.normalizeWhiteFirstEmptyRoot(history, false);
    check(!root.blackToPlay, "handicap root stays White to play");
    check(root.getPlayouts() == 964 && Math.abs(root.winrate - 99.09) < 1e-9, "handicap root analysis preserved");

    BoardData root2 = whiteFirstRootWithSavedAnalysis();
    root2.addProperty("HA", "3");
    BoardHistoryList history2 = new BoardHistoryList(root2);
    SGFParser.normalizeWhiteFirstEmptyRoot(history2, false);
    check(!root2.blackToPlay, "HA[3] property root stays White to play");
    check(root2.getPlayouts() == 964, "HA[3] root analysis preserved");
  }

  private static void testSetupStonesUntouched() {
    // Root stones present even without the caller's setup flag: must not normalize.
    BoardData root = whiteFirstRootWithSavedAnalysis();
    root.stones[0] = Stone.BLACK;
    BoardHistoryList history = new BoardHistoryList(root);
    SGFParser.normalizeWhiteFirstEmptyRoot(history, false);
    check(!root.blackToPlay, "root with setup stones stays White to play");
    check(root.getPlayouts() == 964, "setup-stone root analysis preserved");

    // Caller knows about start stones (AB/AW): skip even if stones array is empty.
    BoardData root2 = whiteFirstRootWithSavedAnalysis();
    BoardHistoryList history2 = new BoardHistoryList(root2);
    SGFParser.normalizeWhiteFirstEmptyRoot(history2, true);
    check(!root2.blackToPlay && root2.getPlayouts() == 964, "hasSetupStones=true skips normalization");

    // AB property present on the root: skip.
    BoardData root3 = whiteFirstRootWithSavedAnalysis();
    root3.addProperty("AB", "aa");
    BoardHistoryList history3 = new BoardHistoryList(root3);
    SGFParser.normalizeWhiteFirstEmptyRoot(history3, false);
    check(!root3.blackToPlay && root3.getPlayouts() == 964, "AB property root skips normalization");
  }

  private static void testUserCommentPreserved() {
    BoardData root = whiteFirstRootWithSavedAnalysis();
    root.comment =
        "\u5f15\u64ce\u89c4\u5219: \u4e2d\u56fd\u89c4\u5219\n"
            + "\n"
            + "\u6211\u7684\u6279\u6ce8\uff1a\u5e03\u5c40\u91cd\u70b9\n"
            + "\n"
            + "\u9ed1\u68cb \u80dc\u7387: 1.2%\n"
            + "\u9886\u5148: 14.0  \u4e0d\u786e\u5b9a\u5ea6: 16\n"
            + "(KataGo / 1k \u8ba1\u7b97\u91cf)\n"
            + "\u8d34\u76ee: 7.5";
    BoardHistoryList history = new BoardHistoryList(root);
    SGFParser.normalizeWhiteFirstEmptyRoot(history, false);
    check(
        "引擎规则: 中国规则\n\n我的批注：布局重点".equals(root.comment),
        "user text preserved, auto block stripped; got: [" + root.comment + "]");
    check(root.blackToPlay && root.getPlayouts() == 0, "root normalized with user comment");
  }
}
