package featurecat.lizzie.ui.command;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Curated bilingual search vocabulary derived from the feature inventory
 * (docs/team/feature-inventory.md). It only adds search-only synonyms; display titles, paths,
 * tooltips and the real shortcut hints always come from the original JMenuItem.
 */
final class CommandKeywords {
  private CommandKeywords() {}

  private static final String[][] RULES = {
    {
      "file|文件|sgf|棋谱",
      "file sgf kifu load save open export 文件 棋谱 打开 保存 加载 导出"
    },
    {
      "view|显示|panel|面板|layout",
      "view panel layout show hide 显示 视图 面板 隐藏 布局"
    },
    {"game|对局|对弈", "game play match 对局 对弈 落子"},
    {"analyze|analysis|分析", "analysis analyze ai engine 分析 引擎"},
    {"edit|编辑", "edit board 编辑 棋盘 修改"},
    {
      "share|分享|上传|kifu search|棋谱查询",
      "share upload link search 分享 上传 查询 搜索 棋谱"
    },
    {"sync|同步|live|直播", "sync live stream 同步 直播"},
    {"help|帮助|manual|说明", "help manual about 帮助 关于 说明"},
    {
      "setting|设置|config|配置|preferences",
      "settings config preferences 设置 配置 选项"
    },
    {"contribute|贡献|training|训练", "contribute training distributed 贡献 训练 分布式"},
    {
      "quicklink|quick link|快速启动",
      "quick links launcher program 快速启动 外部程序"
    },
    {
      "hawk|bad move|鹰眼|恶手|吻合",
      "hawk eye hawkeye blunder accuracy mistake review 鹰眼 恶手 失误 吻合度"
    },
    {"flash|闪电", "flash quick parallel kata-analyze ownership 闪电 快速分析"},
    {"batch|批量", "batch queue multi files 批量 队列 多文件"},
    {
      "tsume|死活|吃子",
      "tsumego life death problem capture 死活 死活题 做题 杀棋 吃子"
    },
    {
      "engine game|new engine game|引擎对战|引擎对局|pk|对战",
      "pk engine game match engine-vs-engine 引擎对战 对战 对局"
    },
    {"double|双引擎", "double engine two engines 双引擎 两个引擎"},
    {
      "estimate|形势判断|kata estimate|kata评估",
      "estimate territory score lead zen katago 形势判断 形势 评估 目差 领地"
    },
    {"final score|终局数子|score result", "final score counting result 终局 数子 结果"},
    {"auto play|自动播放|replay", "auto play replay 自动播放 回放 自动"},
    {"auto analyze|自动分析", "auto analyze 自动分析 自动"},
    {"live|直播|yike|弈客", "live stream yike room 直播 弈客 大厅"},
    {"fox|野狐|tencent|腾讯", "fox tencent kifu records 野狐 腾讯 棋谱"},
    {
      "readboard|棋盘同步|识别|sync board|sync",
      "readboard sync capture screen recognition 棋盘同步 识别 同步 截图"
    },
    {"theme|主题|appearance|外观", "theme appearance skin 主题 外观"},
    {
      "language|语言|中文|english|한국어|日本語",
      "language locale 语言 中文 英文 韩文 日文"
    },
    {"font|字体|字号", "font size text 字体 字号"},
    {"sound|声音|音效", "sound audio 声音 音效"},
    {
      "candidate|候选|选点|suggestion",
      "candidate suggestion move 候选 选点 推荐"
    },
    {"winrate|win rate|胜率", "winrate graph 胜率 胜率图 目差"},
    {"comment|批注|评论|注释", "comment annotation 批注 评论 注释"},
    {
      "markup|标记|画图|涂鸦|free drawing",
      "markup label circle square triangle eraser draw painting 标记 画图 涂鸦 绘图"
    },
    {"coordinate|坐标", "coordinates 坐标"},
    {
      "move number|手数|move rank|落子评价",
      "move number rank 手数 落子评价"
    },
    {"next move hint|下一手|hint", "hint next move 下一手 提示"},
    {
      "heatmap|热点|raw net|纯网络",
      "heatmap ownership raw net 热点 纯网络 归属"
    },
    {"policy|策略", "policy raw net 策略 纯网络"},
    {"cache|缓存", "cache clear 缓存 清除"},
    {"gtp|console|控制台", "gtp console command 控制台 命令"},
    {"update|版本|更新", "update version 更新 版本"},
    {"tool bar|toolbar|工具栏", "toolbar tool bar 工具栏 工具"},
    {"kata|engine|引擎|katago", "engine katago kata 引擎"},
    {
      "pda|wrn|playout|visits",
      "pda wrn visits playouts 参数 权重"
    },
    {"allow|avoid|允许|避免", "allow avoid region force 允许 避免 区域"},
    {"pass|停一手|弃权", "pass 停一手 弃权"},
    {"resign|认输", "resign 认输"},
    {
      "set as main|设为主分支|main trunk|主分支",
      "main branch trunk 主分支 主线"
    },
    {"delete|删除|remove", "delete remove 删除"},
    {"pause|暂停", "pause continue resume 暂停 继续"},
    {"board size|棋盘大小", "board size 棋盘 大小"},
    {"komi|贴目", "komi 贴目"},
    {"handicap|让子", "handicap 让子"},
    {"try play|试下|try", "try play variation 试下 试走"},
    {"always on top|置顶|window", "always on top window 置顶 窗口"},
    {"accuracy|吻合|评分", "accuracy match score 吻合度 评分"},
    {"blunder|恶手|失误", "blunder mistake 恶手 失误"}
  };

  static List<String> enrich(
      List<String> path,
      String rawLabel,
      String title,
      String tooltip,
      String shortcutHint,
      String accelerator,
      String actionCommand) {
    StringBuilder haystack = new StringBuilder();
    if (path != null) {
      for (String segment : path) {
        if (segment != null) haystack.append(' ').append(segment);
      }
    }
    if (rawLabel != null) haystack.append(' ').append(rawLabel);
    if (title != null) haystack.append(' ').append(title);
    if (tooltip != null) haystack.append(' ').append(tooltip);
    if (shortcutHint != null) haystack.append(' ').append(shortcutHint);
    if (accelerator != null) haystack.append(' ').append(accelerator);
    if (actionCommand != null) haystack.append(' ').append(actionCommand);
    String hay = haystack.toString().toLowerCase(Locale.ROOT);

    Set<String> keywords = new LinkedHashSet<String>();
    for (String[] rule : RULES) {
      if (containsAny(hay, rule[0])) addAll(keywords, rule[1]);
    }
    if (actionCommand != null && !actionCommand.trim().isEmpty()) {
      keywords.add(actionCommand);
    }
    return Collections.unmodifiableList(new ArrayList<String>(keywords));
  }

  private static boolean containsAny(String haystack, String triggers) {
    for (String trigger : triggers.split("\\|")) {
      if (!trigger.isEmpty() && haystack.contains(trigger)) return true;
    }
    return false;
  }

  private static void addAll(Set<String> target, String spaceSeparated) {
    for (String keyword : spaceSeparated.split("\\s+")) {
      if (!keyword.isEmpty()) target.add(keyword);
    }
  }
}
