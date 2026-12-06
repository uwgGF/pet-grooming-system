package voting;
import java.io.*;
import java.util.*;
public class VotingSystem {
private static final String COMPETITOR_FILE = "src/voting/competitor.txt";
private static final String VOTER_FILE = "src/voting/voter.txt";
private static final String RESULT_FILE = "src/voting/result.txt";
private List<Competitor> competitors;
private Map<Voter, Boolean> userLoginStatus;
private List<Voter> voters = new ArrayList<>();
private boolean isVotingOpen = true;
public VotingSystem() {
competitors = new ArrayList<>();
userLoginStatus = new HashMap<>();
}
public void readCompetitors() {
try {
BufferedReader br = new BufferedReader(new FileReader(COMPETITOR_FILE));
String competitorInfo;
while ((competitorInfo = br.readLine()) != null) {
String[] str = competitorInfo.split(",");
Competitor competitor = new Competitor(str[0], Double.parseDouble(str[1]), str[2]);
competitors.add(competitor);
}
br.close();
} catch (IOException e) {
e.printStackTrace();
}
}
public void readVoters() {
try {
File file = new File(VOTER_FILE);
if (!file.exists()) {
file.createNewFile();
System.out.println("创建选民信息文件成功！");
return;
}
ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file));
while (ois.available() > 0) {
Object object = ois.readObject();
if (object instanceof Voter voter) {
voters.add(voter);
}
}
ois.close();
} catch (Exception e) {
e.printStackTrace();
}
}
public List<Voter> getVoters() {
return voters;
}
public void register() {
Scanner sc = new Scanner(System.in);
System.out.println("请输入您的学号、姓名和（密码）：");
int id = sc.nextInt();
String name = sc.next();
String password = sc.next();
for (Voter v : voters) {
if (v.getId() == id) {
System.out.println("注册失败，该学号已存在！");
return;
}
}
Voter newVoter = new Voter(id, name, password);
voters.add(newVoter);
try {
ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(VOTER_FILE));
for (Voter v : voters) {
oos.writeObject(v);
}
oos.close();
System.out.println("注册成功！");
} catch (IOException e) {
e.printStackTrace();
}
}
public Voter login() {
Scanner sc = new Scanner(System.in);
System.out.println("请输入您的学号和密码（空格分隔）：");
int targetId = sc.nextInt();
String targetPassword = sc.next();
for (Voter v : voters) {
if (v.getId() == targetId && v.getPassword().equals(targetPassword)) {
userLoginStatus.put(v, true);
return v;
}
}
System.out.println("登录失败，请检查学号或密码！");
return null;
}
public void showCompetitors() {
System.out.println("==========候选人信息==========");
for (Competitor c : competitors) {
System.out.println(c);
}
}
public void vote(Voter voter) {
if (!userLoginStatus.getOrDefault(voter, false)) {
System.out.println("请先登录后投票！");
return;
}
if (voter.getVoteNumbers() >= 2) {
System.out.println("您已投过票，不能再投票！");
return;
}
showCompetitors();
Scanner sc = new Scanner(System.in);
System.out.println("请输入您要选择的候选人编号：");
int index = sc.nextInt() - 1;
if (index < 0 || index >= competitors.size()) {
System.out.println("无效选择！");
return;
}
Competitor competitor = competitors.get(index);
competitor.incrementVotes();
voter.setVoteNumbers(voter.getVoteNumbers() + 1);
System.out.println("投票成功！");
}
public void saveResults() {
try {
BufferedWriter bw = new BufferedWriter(new FileWriter(RESULT_FILE));
bw.write("排名\t姓名\t学分\t得票数\n");
bw.newLine();
List<Competitor> sorted = new ArrayList<>(competitors);
sorted.sort((c1, c2) -> Integer.compare(c2.getVoteCount(), c1.getVoteCount()));
for (int i = 0; i < sorted.size(); i++) {
Competitor c = sorted.get(i);
bw.write((i + 1) + "\t" + c.getName() + "\t" + c.getCredits() + "\t" + c.getVoteCount());
bw.newLine();
}
bw.close();
System.out.println("投票结果已保存到result.txt文件！");
} catch (IOException e) {
e.printStackTrace();
}
}
}