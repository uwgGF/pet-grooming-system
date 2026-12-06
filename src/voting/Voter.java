package voting;
import java.io.Serializable;
public class Voter implements Serializable {
private static final long serialVersionUID = 8964051387374723L;
private int id;
private String name;
private String password;
private int voteNumbers;
public Voter(int id, String name, String password) {
this.id = id;
this.name = name;
this.password = password;
this.voteNumbers = 0;
}
public int getId() {
return id;
}
public String getPassword() {
return password;
}
public int getVoteNumbers() {
return voteNumbers;
}
public void setVoteNumbers(int voteNumbers) {
this.voteNumbers = voteNumbers;
}
@Override
public String toString() {
return "学号=" + id + ", 姓名=" + name + "";
}
}