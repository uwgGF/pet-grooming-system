package voting;
import java.io.Serializable;
public class Competitor implements Serializable {
    private static final long serialVersionUID = 1L;
    private String name;
    private double credits;
    private String pledge;
    private int voteCount;
    public Competitor(String name, double credits, String pledge) {
        this.name = name;
        this.credits = credits;
        this.pledge = pledge;
        this.voteCount = 0;
    }
    public String getName() {
        return name;    // 返回name属性
    }
    public double getCredits() {
        return credits;
    }
    public String getPledge() {
        return pledge;
    }
    public int getVoteCount() {
        return voteCount;
    }
    public void incrementVotes() {
        voteCount++;
    }
    @Override
    public String toString() {
        return "候选人=" + name + ", 学分=" + credits + ", 竞选宣言=" + pledge + "";
    }
}