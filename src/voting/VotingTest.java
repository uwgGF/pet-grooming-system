package voting;
import java.util.Scanner;
public class VotingTest {
public static void main(String[] args) {
Scanner sc = new Scanner(System.in);
VotingSystem vs = new VotingSystem();
vs.readCompetitors();
vs.readVoters();
while (true) {
System.out.println("==========班干部竞选投票系统==========");
System.out.println("1. 注册");
System.out.println("2. 登录");
System.out.println("3. 查看候选人");
System.out.println("4. 投票");
System.out.println("5. 保存结果并退出");
System.out.println("请选择操作：");
int choice = sc.nextInt();
switch (choice) {
case 1:
vs.register();
break;
case 2:
Voter voter = vs.login();
if (voter != null) {
System.out.println("登录成功！欢迎 " + voter);
}
break;
case 3:
vs.showCompetitors();
break;
case 4:
System.out.println("请输入您的学号：");
int id = sc.nextInt();
Voter v = null;
for (Voter voterItem : vs.getVoters()) {
if (voterItem.getId() == id) {
v = voterItem;
break;
}
}
if (v != null) {
vs.vote(v);
} else {
System.out.println("用户不存在！");
}
break;
case 5:
vs.saveResults();
System.out.println("感谢使用，再见！");
return;
default:
System.out.println("无效选择！");
}
}
}
}