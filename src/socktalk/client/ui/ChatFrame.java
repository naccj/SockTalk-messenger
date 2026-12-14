package socktalk.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Image;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import socktalk.client.Theme;
import socktalk.client.net.ConnectionManager;
import socktalk.client.net.FileTransferClient;
import socktalk.client.ui.component.BubblePanel;
import socktalk.client.ui.component.EmoticonPicker;
import socktalk.client.ui.component.NoticePanel;
import socktalk.common.Message;
import socktalk.common.Protocol;

// 개별 채팅방 창 - 메시지, 이모티콘, 파일 송수신 및 방 공지, 참여자 목록, 방 나가기 UI
public class ChatFrame extends JFrame{
	private ConnectionManager cm;
	private String roomId;
	private String roomTitle;
	private String roomType;
	private String myId;
	
	private NoticePanel noticePanel;
	private JButton membersBtn;
	private DefaultListModel<String[]> membersListModel = new DefaultListModel<>();
	// 방 나가기 시 MainFrame 쪽 저장 내역(대화, 공지, 참여자)을 정리하기 위한 콜백
	private Runnable onLeaveRoom;
	private JPanel messageListPanel;
	private JScrollPane scrollPane;
	private JTextField inputField;
	private JButton sendBtn;
	private JButton fileBtn;
	private JButton emoticonBtn;
	
	// 외부 도움(공식문서): Logger 사용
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
	
	public void setOnLeaveRoom(Runnable onLeaveRoom) {
		this.onLeaveRoom = onLeaveRoom;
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
		
		JPanel headerLeft = new JPanel(new BorderLayout(0, 2));
		headerLeft.setOpaque(false);
		
		JLabel titleLabel = new JLabel(roomTitle);
		titleLabel.setFont(new Font(Theme.FONT, Font.BOLD, 16));
		titleLabel.setForeground(Theme.TEXT);
		
		String typeText = "DEPT".equals(roomType) ? "부서 단체방" : "GROUP".equals(roomType) ? "그룹 채팅" : "1:1 채팅";
		JLabel typeLabel = new JLabel(typeText);
		typeLabel.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		typeLabel.setForeground(Theme.TEXT_MUTED);
		
		headerLeft.add(titleLabel, BorderLayout.NORTH);
		headerLeft.add(typeLabel, BorderLayout.SOUTH);
		
		membersBtn = createHeaderButton("참여자(0)", Theme.BG, Theme.TEXT);
		membersBtn.addActionListener(e -> showMembersDialog());
		
		JButton noticeBtn = createHeaderButton("공지", Theme.SUB, Theme.TEXT);
		noticeBtn.addActionListener(e -> handleSetRoomNotice());
		
		JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		headerRight.setOpaque(false);
		headerRight.add(membersBtn);
		headerRight.add(noticeBtn);
		
		if (!"DEPT".equals(roomType)) {
			JButton leaveBtn = createHeaderButton("나가기", Theme.BG, Theme.STATUS_BUSY);
			leaveBtn.addActionListener(e -> handleLeaveRoom());
			headerRight.add(leaveBtn);
		}
		
		headerPanel.add(headerLeft, BorderLayout.WEST);
		headerPanel.add(headerRight, BorderLayout.EAST);
		
		noticePanel = new NoticePanel();
		topPanel.add(headerPanel, BorderLayout.NORTH);
		topPanel.add(noticePanel, BorderLayout.SOUTH);
		add(topPanel, BorderLayout.NORTH);
		
		// 메시지 부분
		// 외부 도움(공식문서): BoxLayout(Y_AXIS)으로 말풍선을 위에서 아래로 쌓는 메시지 영역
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
		EmoticonPicker emoticonPicker = new EmoticonPicker(e -> insertEmoticonCode(e.getActionCommand()));
		emoticonBtn.addActionListener(e -> emoticonPicker.show(emoticonBtn, 0, -emoticonPicker.getPreferredSize().height));
		fileBtn = createToolIconButton("/icons/file.png", "파일");
		fileBtn.addActionListener(e -> handleFileUpload());
		
		toolBar.add(emoticonBtn);
		toolBar.add(fileBtn);
		
		bottomPanel.add(inputRow, BorderLayout.CENTER);
		bottomPanel.add(toolBar, BorderLayout.SOUTH);
		add(bottomPanel, BorderLayout.SOUTH);
	}
	
	public void setRoomNotice(String content, String dateText) {
		noticePanel.setNotice(content, dateText);
	}
	
	private JButton createHeaderButton(String text, Color bg, Color fg) {
		JButton btn = new JButton(text);
		btn.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		btn.setBackground(bg);
		btn.setForeground(fg);
		btn.setFocusPainted(false);
		btn.setBorderPainted(false);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		return btn;
	}
	
	// 서버에서 받은 참여자 목록을 모델에 반영하고 헤더 참여자 버튼 인원수 갱신
	public void updateMembers(List<String[]> members) {
		membersListModel.clear();
		if (members != null) {
			for (String[] m : members) {
				membersListModel.addElement(m);
			}
		}
		membersBtn.setText("참여자(" + membersListModel.size() + ")");
	}
	
	// 외부 도움(공식문서): JDialog + JList/DefaultListCellRenderer로 참여자 목록 표시
	private void showMembersDialog() {
		JDialog dialog = new JDialog(this, "참여자 목록 (" + membersListModel.size() + "명)", true);
		dialog.setSize(280, 360);
		dialog.setLocationRelativeTo(this);
		dialog.setLayout(new BorderLayout());
		
		JList<String[]> memberList = new JList<>(membersListModel);
		memberList.setBackground(Theme.SURFACE);
		memberList.setCellRenderer(new DefaultListCellRenderer() {
			@Override
			public Component getListCellRendererComponent(
					JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
				String[] m = (String[]) value;
				String name = m[1];
				
				JPanel row = new JPanel(new BorderLayout());
				row.setBackground(Theme.SURFACE);
				row.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
				
				JLabel nameLbl = new JLabel(name);
				nameLbl.setFont(new Font(Theme.FONT, Font.BOLD, 13));
				nameLbl.setForeground(Theme.TEXT);
				
				row.add(nameLbl);
				return row;
			}
		});
		
		JScrollPane memberScroll = new JScrollPane(memberList);
		memberScroll.setBorder(null);
		dialog.add(memberScroll, BorderLayout.CENTER);
		
		JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
		bottom.setBackground(Theme.SURFACE);
		JButton closeBtn = createHeaderButton("닫기", Theme.BG, Theme.TEXT);
		closeBtn.addActionListener(e -> dialog.dispose());
		bottom.add(closeBtn);
		dialog.add(bottom, BorderLayout.SOUTH);
		
		dialog.setVisible(true);
	}
	
	// 방 나가기
	// ROOM_LEAVE|방ID
	private void handleLeaveRoom() {
		int confirm = JOptionPane.showConfirmDialog(
				this,
				"채팅방을 나가시겠습니까?",
				"방 나가기",
				JOptionPane.YES_NO_OPTION
		);
		if (confirm != JOptionPane.YES_OPTION) {
			return;
		}
		if (cm != null && cm.isConnected()) {
			cm.send(new Message(Protocol.ROOM_LEAVE, roomId));
		}
		if (onLeaveRoom != null) {
			onLeaveRoom.run();
		}
		dispose();
	}
	
	// 방 공지 등록, 수정, 삭제 입력을 받아 서버로 NOTICE_SET 전송(빈 칸으로 보내면 삭제로 간주)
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
	
	// 외부 도움(블로그): 배경 없는 아이콘 툴바 버튼 구성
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
	
	// 외부 도움(공식문서, 블로그): getResource()로 리소스 로딩 및 아이콘 크기 변환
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
	
	// 채팅 전송
	// CHAT|방ID|내용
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
	
	// 선택한 이모티콘을 현재 입력 커서 위치에 ":이름:" 토큰으로 삽입
	private void insertEmoticonCode(String name) {
		String token = ":" + name + ":";
		int pos = inputField.getCaretPosition();
		String current = inputField.getText();
		inputField.setText(current.substring(0, pos) + token + current.substring(pos));
		inputField.setCaretPosition(pos + token.length());
		inputField.requestFocusInWindow();
	}
	
	// 외부 도움(공식문서): Box.createVerticalStrut 간격 추가 및 invokeLater로 스크롤 최하단 이동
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
	
	// 외부 도움(공식문서): UI 멈춤 방지를 위해 별도 데몬 스레드에서 파일 업로드 후 invokeLater로 오류 안내
	public void handleFileUpload() {
		if (cm == null || !cm.isConnected()) {
			return;
		}
		JFileChooser chooser = new JFileChooser();
		int ret = chooser.showOpenDialog(this);
		if (ret != JFileChooser.APPROVE_OPTION) {
			return;
		}
		
		File file = chooser.getSelectedFile();
		if (file.length() <= 0) {
			JOptionPane.showMessageDialog(
					this, 
					"빈 파일은 보낼 수 없습니다.", 
					"전송 불가", 
					JOptionPane.WARNING_MESSAGE
			);
			return;
		}
		
		String host = cm.getServerAddress();
		Thread uploadThread = new Thread(() -> {
			try {
				FileTransferClient.upload(host, myId, roomId, file);
			}catch (IOException e) {
				LOGGER.warning("파일 업로드 실패: " + e.getMessage());
				SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
						ChatFrame.this,
						e.getMessage(),
						"파일 전송 실패",
						JOptionPane.ERROR_MESSAGE
				));
			}
		}, "File-Upload-Thread");
		uploadThread.setDaemon(true);
		uploadThread.start();
	}
	
	// 외부 도움(공식문서): 파일 말풍선의 [저장] 클릭 시 별도 데몬 스레드에서 저장 위치 선택 후 다운로드, invokeLater로 완료/실패 안내
	private void handleFileDownload(String fileId, String fileName) {
		if (cm == null || !cm.isConnected()) {
			return;
		}
		
		JFileChooser chooser = new JFileChooser();
		chooser.setSelectedFile(new File(fileName));
		int ret = chooser.showSaveDialog(this);
		if (ret != JFileChooser.APPROVE_OPTION) {
			return;
		}
		
		File destFile = chooser.getSelectedFile();
		String host = cm.getServerAddress();
		Thread downloadThread = new Thread(() -> {
			try {
				FileTransferClient.download(host, myId, fileId, destFile);
				SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
						ChatFrame.this,
						"파일을 저장했습니다:\n" + destFile.getName(),
						"다운로드 완료",
						JOptionPane.INFORMATION_MESSAGE
				));
			}catch (IOException e) {
				LOGGER.warning("파일 다운로드 실패: " + e.getMessage());
				SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
						ChatFrame.this,
						e.getMessage(),
						"다운로드 실패",
						JOptionPane.ERROR_MESSAGE
				));
			}
		}, "File-Download-Thread");
		
		downloadThread.setDaemon(true);
		downloadThread.start();
	}
	
	// 외부 도움(공식문서): FILE_NOTICE 수신 시 파일 말풍선 추가 후 invokeLater로 스크롤 최하단 이동
	public void appendFileMessage(String senderId, String senderName, String time, String fileId, String fileName, long fileSize) {
		String sizeText = FileTransferClient.formatSize(fileSize);
		BubblePanel bubbleRow = myId.equals(senderId)
				? BubblePanel.myFileMessage(fileName, sizeText, time, e -> handleFileDownload(fileId, fileName))
				: BubblePanel.otherFileMessage(senderName, fileName, sizeText, time, e -> handleFileDownload(fileId, fileName));
		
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
