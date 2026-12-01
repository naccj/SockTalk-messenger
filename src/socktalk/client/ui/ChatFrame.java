package socktalk.client.ui;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.net.URL;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import socktalk.client.Theme;
import socktalk.client.net.ConnectionManager;
import socktalk.client.ui.component.BubblePanel;
import socktalk.client.ui.component.NoticePanel;
import socktalk.common.Message;
import socktalk.common.Protocol;

public class ChatFrame extends JFrame{
	private ConnectionManager cm;
	private String roomId;
	private String roomTitle;
	private String roomType;
	private String myId;
	
	private NoticePanel noticePanel;
	private JPanel messageListPanel;
	private JScrollPane scrollPane;
	private JTextField inputField;
	private JButton sendBtn;
	private JButton fileBtn;
	private JButton emoticonBtn;
	
	private static final Logger LOGGER = Logger.getLogger(ChatFrame.class.getName());
	
	public ChatFrame(ConnectionManager cm, String roomId, String roomTitle, String roomType, String myId) {
		this.cm = cm;
		this.roomId = roomId;
		this.roomTitle = roomTitle;
		this.roomType = roomType;
		this.myId = myId;
		
		initFrame();
		initComponent();
	}
	
	public String getRoomId() {
		return roomId;
	}
	
	private void initFrame() {
		setTitle(roomTitle);
		setSize(420, 620);
		setMinimumSize(new Dimension(360, 480));
		// 대화창만 닫기(메인은 유지)
		setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		setLocationRelativeTo(null);
		setLayout(new BorderLayout());
	}
	
	private void initComponent() {
		JPanel topPanel = new JPanel(new BorderLayout());
		topPanel.setBackground(Theme.SURFACE);
		
		JPanel headerPanel = new JPanel(new BorderLayout());
		headerPanel.setBackground(Theme.SURFACE);
		headerPanel.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
				BorderFactory.createEmptyBorder(12, 16, 12, 16)
		));
		
		JLabel titleLabel = new JLabel(roomTitle);
		titleLabel.setFont(new Font(Theme.FONT, Font.BOLD, 16));
		titleLabel.setForeground(Theme.TEXT);
		
		String typeText = "DEPT".equals(roomType) ? "부서 단체방" : "GROUP".equals(roomType) ? "그룹 채팅" : "1:1 채팅";
		JLabel typeLabel = new JLabel(typeText);
		typeLabel.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		typeLabel.setForeground(Theme.TEXT_MUTED);
		
		JButton noticeBtn = new JButton("공지");
		noticeBtn.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		noticeBtn.setBackground(Theme.SUB);
		noticeBtn.setForeground(Theme.TEXT);
		noticeBtn.setFocusPainted(false);
		noticeBtn.setBorderPainted(false);
		noticeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		noticeBtn.addActionListener(e -> handleSetRoomNotice());
		
		JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		headerRight.setOpaque(false);
		headerRight.add(typeLabel);
		headerRight.add(noticeBtn);
		
		headerPanel.add(titleLabel, BorderLayout.WEST);
		headerPanel.add(headerRight, BorderLayout.EAST);
		
		noticePanel = new NoticePanel();
		topPanel.add(headerPanel, BorderLayout.NORTH);
		topPanel.add(noticePanel, BorderLayout.SOUTH);
		add(topPanel, BorderLayout.NORTH);
		
		// 메시지 부분
		messageListPanel = new JPanel();
		messageListPanel.setLayout(new BoxLayout(messageListPanel, BoxLayout.Y_AXIS));
		messageListPanel.setBackground(Theme.BG);
		messageListPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
		
		// 메시지 처음 시작 부분은 위부터 쌓이게
		JPanel messageWrapper = new JPanel(new BorderLayout());
		messageWrapper.setBackground(Theme.BG);
		messageWrapper.add(messageListPanel, BorderLayout.NORTH);
		
		scrollPane = new JScrollPane(messageWrapper);
		scrollPane.setBorder(null);
		scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);
		add(scrollPane, BorderLayout.CENTER);
		
		JPanel bottomPanel = new JPanel(new BorderLayout());
		bottomPanel.setBackground(Theme.SURFACE);
		bottomPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.DIVIDER));
		
		// 입력줄
		JPanel inputRow = new JPanel(new BorderLayout(8, 0));
		inputRow.setBackground(Theme.SURFACE);
		inputRow.setBorder(BorderFactory.createEmptyBorder(10, 12, 6, 12));
		
		inputField = new JTextField();
		inputField.setFont(new Font(Theme.FONT, Font.PLAIN, 13));
		inputField.setForeground(Theme.TEXT);
		inputField.setBackground(Theme.SURFACE);
		inputField.addActionListener(e -> sendMessage());
		
		sendBtn = new JButton("전송");
		sendBtn.setFont(new Font(Theme.FONT, Font.BOLD, 13));
		sendBtn.setBackground(Theme.PRIMARY);
		sendBtn.setForeground(Theme.TEXT_ON_COLOR);
		sendBtn.setFocusPainted(false);
		sendBtn.setBorderPainted(false);
		sendBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		sendBtn.setPreferredSize(new Dimension(68, 34));
		sendBtn.addActionListener(e -> sendMessage());
		
		inputRow.add(inputField, BorderLayout.CENTER);
		inputRow.add(sendBtn, BorderLayout.EAST);
		
		JPanel toolBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
		toolBar.setBackground(Theme.SURFACE);
		toolBar.setBorder(BorderFactory.createEmptyBorder(0, 8, 6, 8));
		
		emoticonBtn = createToolIconButton("/icons/emoticon.png", "이모티콘");
		fileBtn = createToolIconButton("/icons/file.png", "파일");
		
		toolBar.add(emoticonBtn);
		toolBar.add(fileBtn);
		
		bottomPanel.add(inputRow, BorderLayout.CENTER);
		bottomPanel.add(toolBar, BorderLayout.SOUTH);
		add(bottomPanel, BorderLayout.SOUTH);
	}
	
	public void setRoomNotice(String content, String dateText) {
		noticePanel.setNotice(content, dateText);
	}
	
	private void handleSetRoomNotice() {
		String input = (String)JOptionPane.showInputDialog(
				this,
				"방 공지 내용을 입력하세요.",
				"방 공지",
				JOptionPane.PLAIN_MESSAGE,
				null,
				null,
				noticePanel.getCurrentContent()
		);
		
		if (input == null) {
			return;
		}
		
		String trimmed = input.trim();
		if (trimmed.isEmpty()) {
			if (noticePanel.getCurrentContent().isEmpty()) {
				return;
			}
			int confirm = JOptionPane.showConfirmDialog(
					this,
					"현재 방 공지를 삭제하시겠습니까?",
					"공지 삭제",
					JOptionPane.YES_NO_OPTION
			);
			
			if (confirm != JOptionPane.YES_OPTION) {
				return;
			}
		}
		
		if (cm != null && cm.isConnected()) {
			cm.send(new Message(Protocol.NOTICE_SET, roomId, trimmed));
		}
	}
	
	private JButton createToolIconButton(String iconPath, String label) {
		ImageIcon icon = loadScaledIcon(iconPath, 20, 20);
		JButton btn = (icon != null) ? new JButton(icon) : new JButton(label);
		btn.setToolTipText(label);
		btn.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		btn.setBackground(Theme.SURFACE);
		btn.setForeground(Theme.TEXT_MUTED);
		btn.setFocusPainted(false);
		btn.setBorderPainted(false);
		btn.setContentAreaFilled(false);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		return btn;
		
	}
	
	private ImageIcon loadScaledIcon(String path, int width, int height) {
		URL imgUrl = getClass().getResource(path);
		if (imgUrl == null) {
			LOGGER.warning("아이콘 리소스를 찾을 수 없음: " + path);
			return null;
		}
		ImageIcon origin = new ImageIcon(imgUrl);
		Image scaled = origin.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
		return new ImageIcon(scaled);
	}
	
	private void sendMessage() {
		String text = inputField.getText().trim();
		// 입력칸이 비어있으면 전송 x
		if (text.isEmpty()) {
			return;
		}
		if (cm != null && cm.isConnected()) {
			cm.send(new Message(Protocol.CHAT, roomId, text));
		}
		inputField.setText("");
		inputField.requestFocusInWindow();
	}
	
	public void appendMessage(String senderId, String senderName, String time, String content) {
		BubblePanel bubbleRow = myId.equals(senderId) 
				? BubblePanel.myMessage(content, time) : BubblePanel.otherMessage(senderName, content, time);
		
		messageListPanel.add(bubbleRow);
		messageListPanel.add(Box.createVerticalStrut(8));
		messageListPanel.revalidate();
		messageListPanel.repaint();
		
		SwingUtilities.invokeLater(() -> {
			JScrollBar bar = scrollPane.getVerticalScrollBar();
			bar.setValue(bar.getMaximum());
		});
	}	
}
