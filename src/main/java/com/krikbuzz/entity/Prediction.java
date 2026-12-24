package com.krikbuzz.entity;

import jakarta.persistence.*;

// unique constraint: ek fan, ek over, ek hi prediction
@Entity
@Table(name = "predictions", uniqueConstraints =
        @UniqueConstraint(columnNames = {"userId", "matchId", "gameNo", "innings", "overNo"}))
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String userName;
    private String matchId;
    private int gameNo;
    private int innings;
    private int overNo;
    private String bucket;
    private Integer points;   // null = abhi score nahi hua

    protected Prediction() {}

    public Prediction(Long userId, String userName, String matchId, int gameNo, int innings, int overNo,
                      String bucket) {
        this.userId = userId;
        this.userName = userName;
        this.matchId = matchId;
        this.gameNo = gameNo;
        this.innings = innings;
        this.overNo = overNo;
        this.bucket = bucket;
    }

    public String getBucket() { return bucket; }
    public void setPoints(Integer points) { this.points = points; }
}
