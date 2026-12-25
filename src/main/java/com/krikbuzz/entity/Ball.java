package com.krikbuzz.entity;

import jakarta.persistence.*;

// Ek delivery = database ki ek row
@Entity
@Table(name = "balls", uniqueConstraints = @UniqueConstraint(columnNames = {"matchId", "seq"}))
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matchId;
    private long seq;            // har ball par +1, kabhi reset nahi
    private int gameNo;          // demo match ka kaunsa round
    private int innings;
    private int overNo;
    private int ballNo;
    private String batter;
    private String bowler;
    private int runs;            // bat se
    private int extras;          // wide ya no-ball ka run

    @Enumerated(EnumType.STRING)
    private ExtraType extraType = ExtraType.NONE;

    private boolean wicket;
    private int totalRuns;       // is ball ke BAAD ka score
    private int totalWickets;
    private int legalBalls;
    private int target;          // sirf 2nd innings me, warna 0

    @Column(length = 200)
    private String commentary;   // AI wali line; null ho to template dikhta hai

    // wide aur no-ball over me count nahi hote
    public boolean isLegal() { return extraType == ExtraType.NONE; }

    public String getCommentary() { return commentary; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public long getSeq() { return seq; }
    public void setSeq(long seq) { this.seq = seq; }
    public int getGameNo() { return gameNo; }
    public void setGameNo(int gameNo) { this.gameNo = gameNo; }
    public int getInnings() { return innings; }
    public void setInnings(int innings) { this.innings = innings; }
    public int getOverNo() { return overNo; }
    public void setOverNo(int overNo) { this.overNo = overNo; }
    public int getBallNo() { return ballNo; }
    public void setBallNo(int ballNo) { this.ballNo = ballNo; }
    public String getBatter() { return batter; }
    public void setBatter(String batter) { this.batter = batter; }
    public String getBowler() { return bowler; }
    public void setBowler(String bowler) { this.bowler = bowler; }
    public int getRuns() { return runs; }
    public void setRuns(int runs) { this.runs = runs; }
    public int getExtras() { return extras; }
    public void setExtras(int extras) { this.extras = extras; }
    public ExtraType getExtraType() { return extraType; }
    public void setExtraType(ExtraType extraType) { this.extraType = extraType; }
    public boolean isWicket() { return wicket; }
    public void setWicket(boolean wicket) { this.wicket = wicket; }
    public int getTotalRuns() { return totalRuns; }
    public void setTotalRuns(int totalRuns) { this.totalRuns = totalRuns; }
    public int getTotalWickets() { return totalWickets; }
    public void setTotalWickets(int totalWickets) { this.totalWickets = totalWickets; }
    public int getLegalBalls() { return legalBalls; }
    public void setLegalBalls(int legalBalls) { this.legalBalls = legalBalls; }
    public int getTarget() { return target; }
    public void setTarget(int target) { this.target = target; }
}
