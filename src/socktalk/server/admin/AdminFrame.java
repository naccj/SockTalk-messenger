package socktalk.server.admin;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import socktalk.server.ServerMain;

/**
 * 관리자 화면 : 사용자 목록과 계정추가, 부서이동
 */

public class AdminFrame extends JFrame{
	private static final String DIRECT = "직접 입력";
	
	private ServerMain server;
	private UserTablePanel p_users;

	private JTextField t_id;
	private JPasswordField t_pw;
	private JTextField t_name;
	private JComboBox<String> cb_addDept;
	private JTextField t_newDept;
	private JButton b_add;
	private JTextField t_selected;
	private JTextField t_curDept;
	private JComboBox<String> cb_mvDept;
	private JTextField t_mvDept;
	private JButton b_mv;
	
	
	public AdminFrame(ServerMain server) {
		super("SockTalk Admin");
		this.server = server;
		
		buildGUI();
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setSize(600, 450);
		
		refreshUsers();
	}
	
	private void buildGUI() {
		setLayout(new BorderLayout(10,10));
		
		p_users = new UserTablePanel();
		
		p_users.setOnSelect(() -> onSelectUser());
		
		JPanel right = new JPanel(new GridLayout(2,1,10,10));
		
		right.add(buildAddPanel());
		right.add(buildMvPanel());

		add(p_users, BorderLayout.CENTER);
		add(right, BorderLayout.EAST);
	}
	
	private JPanel buildAddPanel() {

		t_id = new JTextField(14);
		t_pw = new JPasswordField(14);
		t_name = new JTextField(14);
		cb_addDept = new JComboBox<String>();
		t_newDept = new JTextField(14);
		b_add = new JButton("추가");
		
		cb_addDept.addActionListener(e -> onDeptChoice(cb_addDept, t_newDept));
		b_add.addActionListener(e -> addAcc());	
		
		JPanel lb = new JPanel(new GridLayout(5,1));
		
		lb.add(new JLabel("아이디"));
		lb.add(new JLabel("비밀번호"));
		lb.add(new JLabel("이름"));
		lb.add(new JLabel("부서"));
		lb.add(new JLabel("추가할 부서명"));
		
		JPanel field = new JPanel(new GridLayout(5,1));
		
		field.add(t_id);
		field.add(t_pw);
		field.add(t_name);
		field.add(cb_addDept);
		field.add(t_newDept);
		
		JPanel form = new JPanel(new BorderLayout(6,0));
		
		form.add(lb, BorderLayout.WEST);
		form.add(field, BorderLayout.CENTER);
		
		JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		
		btnRow.add(b_add);
		
		JPanel p = new JPanel(new BorderLayout(0,6));
		
		p.setBorder(BorderFactory.createTitledBorder("계정 추가"));
		p.add(form, BorderLayout.NORTH);
		p.add(btnRow, BorderLayout.CENTER);
		
		return p;
	}
	
	private JPanel buildMvPanel() {
		t_selected = new JTextField(14);
		t_curDept = new JTextField(14);
		cb_mvDept = new JComboBox<String>();
		t_mvDept = new JTextField(14);
		b_mv = new JButton("이동");
		
		t_selected.setEditable(false);
		t_curDept.setEditable(false);
		
		cb_mvDept.addActionListener(e -> onDeptChoice(cb_mvDept, t_mvDept));
		b_mv.addActionListener(e -> mvDept());
		
		JPanel lb = new JPanel(new GridLayout(4,1));
		
		lb.add(new JLabel("선택 사용자"));
		lb.add(new JLabel("현재 부서"));
		lb.add(new JLabel("이동할 부서"));
		lb.add(new JLabel("추가할 부서명"));
		
		JPanel field = new JPanel(new GridLayout(4,1));
		
		field.add(t_selected);
		field.add(t_curDept);
		field.add(cb_mvDept);
		field.add(t_mvDept);
		
		JPanel form = new JPanel(new BorderLayout(6,0));
		
		form.add(lb, BorderLayout.WEST);
		form.add(field, BorderLayout.CENTER);
		
		JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		
		btnRow.add(b_mv);
		
		JPanel p = new JPanel(new BorderLayout(0,6));
		
		p.setBorder(BorderFactory.createTitledBorder("부서 이동"));
		p.add(form, BorderLayout.NORTH);
		p.add(btnRow, BorderLayout.CENTER);
		
		return p;
	}
	
	/* 사용자 목록을 읽어 표와 부서 콤보박스 갱신 */
	private void refreshUsers() {
		p_users.loadUsers(server.getUserRows());
		refreshDeptCb();
	}
	
	/* 표의 부서로 콤보박스를 채움 */
	private void refreshDeptCb() {
		Vector<String> depts = p_users.getDepts();
		
		depts.add(DIRECT);
		fillCb(cb_addDept, depts);
		fillCb(cb_mvDept, depts);
		onDeptChoice(cb_addDept, t_newDept);
		onDeptChoice(cb_mvDept, t_mvDept);
	}
	
	private void fillCb(JComboBox<String> cb, Vector<String> depts) {
		Object old = cb.getSelectedItem();
		
		cb.removeAllItems();
		for (String d :depts) {
			cb.addItem(d);
		}
		if (old != null && depts.contains(old)) {
			cb.setSelectedItem(old);
		}
	}
	
	/* 표에서 행선택시 */
	private void onSelectUser() {
		String[] u = p_users.getSelectedUser();
		
		if (u == null) {
			t_selected.setText("");
			t_curDept.setText("");
			return;
		}
		t_selected.setText(u[0] + " (" + u[1] + ")");
		t_curDept.setText(u[2]);
 	}
	
	/* 직접 입력 선택시 새 부서명 칸을 켬 */
	private void onDeptChoice(JComboBox<String> cb, JTextField t) {
		boolean direct = DIRECT.equals(cb.getSelectedItem());
		
		t.setEnabled(direct);
		if (!direct) {
			t.setText("");
		}
	}
	
	/* 콤보박스 값에 따라 부서를 돌려줌*/
	private String getDeptVal(JComboBox<String> cb, JTextField t) {
		Object sel = cb.getSelectedItem();
		
		if (sel == null) {
			return "";
		}
		if (DIRECT.equals(sel)) {
			return t.getText().trim();
		}
		return (String) sel;
	}
	
	/* 입력 검사 및 서버에 계정 추가 */
	private void addAcc() {
		String id = t_id.getText().trim();
		String pw = new String(t_pw.getPassword());
		String name = t_name.getText().trim();
		String dept = getDeptVal(cb_addDept, t_newDept);
		
		if (id.isEmpty() || pw.isEmpty() || name.isEmpty() || dept.isEmpty()) {
			showResult("아이디, 비밀번호, 이름, 부서를 모두 입력하세요.");
			return;
		}
		
		String err = server.addAcc(id, pw, name, dept);
		
		if(err != null) {
			showResult(err);
			return;
		}
		clearAddForm();
		refreshUsers();
		showResult("계정을 추가했습니다.");
	}
	
	/* 선택한 사용자의 부서를 옮김 */
	private void mvDept() {
		String[] u = p_users.getSelectedUser();
		
		if (u == null) {
			showResult("부서를 옮길 사용자를 선택하세요.");
			return;
		}
		
		String dept = getDeptVal(cb_mvDept, t_mvDept);
		
		if (dept.isEmpty()) {
			showResult("이동할 부서를 입력하세요.");
			return;
		}
		
		String err = server.mvDept(u[0], dept);
		
		if (err != null) {
			showResult(err);
			return;
		}
		refreshUsers();
		showResult(u[0] + " 님을 " + dept + "부서로 옮겼습니다.");
	}
	
	private void clearAddForm() {
		t_id.setText("");
		t_pw.setText("");
		t_name.setText("");
		t_newDept.setText("");
	}
	
	private void showResult(String msg) {
		JOptionPane.showMessageDialog(this, msg, "SockTalk Admin", JOptionPane.INFORMATION_MESSAGE);
	}
	
	public static void open(ServerMain server) {
		SwingUtilities.invokeLater(() -> new AdminFrame(server).setVisible(true));
	}
}
