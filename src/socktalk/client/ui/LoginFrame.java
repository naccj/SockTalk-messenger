package socktalk.client.ui;

import java.awt.Font;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import socktalk.client.Theme;
import socktalk.client.net.ConnectionManager;
import socktalk.client.net.MessageListener;
import socktalk.common.Message;
import socktalk.common.Protocol;

// 아이디, 비밀번호로 서버에 로그인하고 성공 시 MainFrame으로 전환하는 로그인 창
public class LoginFrame extends JFrame {
	private ConnectionManager cm;
	private JPanel panel;
	private JTextField idField;
	// 외부 도움(공식문서): 비밀번호를 가려서 입력받는 JPasswordField 사용
	private JPasswordField pwField;
	private JButton loginButton;
	// 외부 도움(공식문서): Logger 사용
	private static final Logger LOGGER = Logger.getLogger(LoginFrame.class.getName());
	
	public LoginFrame(ConnectionManager cm) {
		this.cm = cm;
		
		setTitle("SockTalk Login");
		setBounds(100, 100, 380, 620);
		setResizable(false);
		setLocationRelativeTo(null);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		
		panel = new JPanel();
		panel.setBackground(Theme.BG);
		panel.setBorder(new EmptyBorder(5, 5, 5, 5));
		panel.setLayout(null);
		setContentPane(panel);
		
		// 제목
		JLabel titleLabel = new JLabel("Sock-Talk");
		titleLabel.setFont(new Font(Theme.FONT, Font.BOLD, 26));
		titleLabel.setForeground(Theme.PRIMARY);
		titleLabel.setBounds(122, 120, 300, 35);
		
		// 아이디 입력
		JLabel idLabel = new JLabel("아이디");
		idLabel.setFont(new Font(Theme.FONT, Font.PLAIN, 10));
		idLabel.setForeground(Theme.TEXT);
		idLabel.setBounds(57, 205, 50, 30);
		idField = new JTextField();
		idField.setBounds(57, 230, 265, 35);
		
		
		// 비밀번호 입력
		JLabel pwLabel = new JLabel("비밀번호");
		pwLabel.setFont(new Font(Theme.FONT, Font.PLAIN, 10));
		pwLabel.setForeground(Theme.TEXT);
		pwLabel.setBounds(57, 260, 50, 30);
		pwField = new JPasswordField();
		pwField.setBounds(57, 285, 265, 35);
		
		// 로그인 버튼
		loginButton = new JButton("로그인");
		loginButton.setFont(new Font(Theme.FONT, Font.BOLD, 14));
		loginButton.setBackground(Theme.PRIMARY);
		loginButton.setForeground(Theme.TEXT_ON_COLOR);
		loginButton.setFocusPainted(false);
		loginButton.setBounds(57, 355, 265, 42);
		
		panel.add(titleLabel);
		panel.add(idLabel);
		panel.add(idField);
		panel.add(pwLabel);
		panel.add(pwField);
		panel.add(loginButton);
		
		panel.setFocusable(true);
		panel.requestFocusInWindow();
		
		loginButton.setEnabled(false);
		loginListener();
		
		cm.setMessageListener(new MessageListener() {
			@Override
			public void onMessage(Message msg) {
				if(msg.getType().equals(Protocol.LOGIN_OK)) {
					String id = msg.get(0);
					String name = msg.get(1);
					String dept = msg.get(2);
					// 외부 도움(공식문서): invokeAndWait로 MainFrame 생성이 끝날 때까지 대기해 로그인 직후 메시지 누락 방지
					try {
						SwingUtilities.invokeAndWait(() -> {
							new MainFrame(cm, id, name, dept).setVisible(true);
							dispose();
						});
					} catch (InvocationTargetException | InterruptedException e) {
						LOGGER.log(Level.WARNING, "메인 화면 전환 오류", e);
					}
				}else if(msg.getType().equals(Protocol.LOGIN_FAIL)) {
					String reason = msg.size() > 0 ? msg.get(0) : "로그인에 실패했습니다.";
					SwingUtilities.invokeLater(() -> {
						JOptionPane.showMessageDialog(LoginFrame.this, reason, "로그인 실패", JOptionPane.ERROR_MESSAGE);
						pwField.setText("");
						pwField.requestFocusInWindow();
						updateInputState();
					});
				}
			}

			@Override
			public void onDisconnected() {
				SwingUtilities.invokeLater(() -> {
					JOptionPane.showMessageDialog(LoginFrame.this, "서버와의 연결이 끊어졌습니다.", "연결 끊김", JOptionPane.WARNING_MESSAGE);
					updateInputState();
				});
			}
		});
	}
	
	// 로그인 버튼 클릭, 비밀번호 칸 엔터, 입력 변경 감지 리스너 등록
	private void loginListener() {
		loginButton.addActionListener(e -> tryLogin());
		pwField.addActionListener(e -> tryLogin());
		
		idField.getDocument().addDocumentListener(docListener);
		pwField.getDocument().addDocumentListener(docListener);
	}
	
	private void tryLogin() {
		if(!loginButton.isEnabled()) {
			return;
		}
		String id = idField.getText().trim();
		String pw = new String(pwField.getPassword()).trim();		
		
		// 서버 미연결 시 먼저 접속한 뒤 LOGIN|아이디|비밀번호 메시지 전송
		if(!cm.isConnected()) {
			try {
				cm.connectToServer();
			}catch (IOException e) {
				JOptionPane.showMessageDialog(
						this, 
						"서버에 연결할 수 없습니다.", 
						"접속 실패", 
						JOptionPane.ERROR_MESSAGE
				);
				return;
			}
		}
		
		cm.send(new Message(Protocol.LOGIN, id, pw));
	}
	
	// 아이디와 비밀번호 모두 입력된 상태일 때만 로그인 버튼 활성화
	private void updateInputState() {
		String id = idField.getText().trim();
		String pw = new String(pwField.getPassword()).trim();
		
		boolean isIdField = !id.isEmpty() && !id.equals("아이디를 입력하세요");
		boolean isPwField = !pw.isEmpty() && !pw.equals("비밀번호를 입력하세요");
		
		loginButton.setEnabled(isIdField && isPwField);
	}
	
	// 외부 도움(공식문서): DocumentListener로 텍스트 변경 시마다 로그인 버튼 상태 실시간 갱신
	private DocumentListener docListener = new DocumentListener() {
		@Override
		public void insertUpdate(DocumentEvent e) {
			updateInputState();
		}

		@Override
		public void removeUpdate(DocumentEvent e) {
			updateInputState();
		}

		@Override
		public void changedUpdate(DocumentEvent e) {
			updateInputState();
		}
	};
}
