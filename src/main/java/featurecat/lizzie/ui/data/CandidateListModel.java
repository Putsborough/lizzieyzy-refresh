package featurecat.lizzie.ui.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable snapshot for one candidate-list repaint (docs/team/data-ux-spec.md §4.1). Built once per
 * data version by {@link CandidateListBuilder}; never read from live engine/history objects while
 * painting.
 */
public final class CandidateListModel {
  public final long generation;
  public final int moveNumber;
  public final boolean toPlayBlack;
  public final List<CandidateView> rows;
  public final int totalVisits;
  public final int engineRowCount;
  public final DataState state;
  public final String errorDetail;
  public final boolean stale;

  private CandidateListModel(Builder b) {
    this.generation = b.generation;
    this.moveNumber = b.moveNumber;
    this.toPlayBlack = b.toPlayBlack;
    this.rows =
        b.rows == null
            ? Collections.<CandidateView>emptyList()
            : Collections.unmodifiableList(new ArrayList<CandidateView>(b.rows));
    this.totalVisits = b.totalVisits;
    this.engineRowCount = b.engineRowCount;
    this.state = b.state == null ? DataState.NO_DATA : b.state;
    this.errorDetail = b.errorDetail;
    this.stale = b.stale;
  }

  public static CandidateListModel empty(DataState state, int moveNumber, boolean toPlayBlack) {
    return builder()
        .state(state)
        .moveNumber(moveNumber)
        .toPlayBlack(toPlayBlack)
        .build();
  }

  public static CandidateListModel error(int moveNumber, boolean toPlayBlack, String detail) {
    return builder()
        .state(DataState.ERROR)
        .moveNumber(moveNumber)
        .toPlayBlack(toPlayBlack)
        .errorDetail(detail)
        .build();
  }

  public static Builder builder() {
    return new Builder();
  }

  public boolean isReady() {
    return state == DataState.READY && !rows.isEmpty();
  }

  public int rowCount() {
    return rows.size();
  }

  /** Row index for an exact coordinate name, or -1. */
  public int rowOf(String coordinate) {
    if (coordinate == null) return -1;
    for (int i = 0; i < rows.size(); i++) {
      CandidateView v = rows.get(i);
      if (coordinate.equals(v.coord)) return i;
    }
    return -1;
  }

  public static final class Builder {
    private long generation;
    private int moveNumber;
    private boolean toPlayBlack = true;
    private List<CandidateView> rows;
    private int totalVisits;
    private int engineRowCount;
    private DataState state = DataState.NO_DATA;
    private String errorDetail;
    private boolean stale;

    public Builder generation(long v) {
      this.generation = v;
      return this;
    }

    public Builder moveNumber(int v) {
      this.moveNumber = v;
      return this;
    }

    public Builder toPlayBlack(boolean v) {
      this.toPlayBlack = v;
      return this;
    }

    public Builder rows(List<CandidateView> v) {
      this.rows = v;
      return this;
    }

    public Builder totalVisits(int v) {
      this.totalVisits = v;
      return this;
    }

    public Builder engineRowCount(int v) {
      this.engineRowCount = v;
      return this;
    }

    public Builder state(DataState v) {
      this.state = v == null ? DataState.NO_DATA : v;
      return this;
    }

    public Builder errorDetail(String v) {
      this.errorDetail = v;
      return this;
    }

    public Builder stale(boolean v) {
      this.stale = v;
      return this;
    }

    public CandidateListModel build() {
      return new CandidateListModel(this);
    }
  }
}
