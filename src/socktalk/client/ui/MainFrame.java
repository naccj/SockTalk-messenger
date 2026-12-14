package socktalk.client.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import socktalk.client.Theme;
import socktalk.client.net.ConnectionManager;
import socktalk.client.net.MessageListener;
import socktalk.client.ui.component.EmoticonManager;
import socktalk.client.ui.component.NoticePanel;
import socktalk.common.Message;
import socktalk.common.Protocol;

// 로그인 후 메인 화면: 직원/채팅 목록 탭 전환, 로비 공지, 채팅방 등
public class MainFrame extends JFrame{
	private ConnectionManager cm;
	private String myId;
	private String myName;
	private String myDepartment;
	// 내가 요청한 방 생성 응답일 때만 자동으로 채팅창을 열기 위한 플래그
	private String pendingDmTargetName = null;
	private boolean pendingGroupCreate = false;
	
	// 외부 도움(공식문서): 입력 순서를 유지하며 조회하기 위해 LinkedHashMap 사용
	// <유저 아이디, 유저 정보>
	private Map<String, UserItem> userMap = new LinkedHashMap<>();
	// <방 ID, 방 정보>
	private Map<String, RoomItem> roomMap = new LinkedHashMap<>();
	// <방 ID, 현재 열려 있는 채팅방>
	private Map<String, ChatFrame> openChatFrames = new LinkedHashMap<>();
	// <방 ID, 채팅방 열기 전 도착한 메시지를 포함한 누적 내역>
	private Map<String, List<ChatRecord>> chatHistoryMap = new LinkedHashMap<>();
	// <방 ID, {공지 내용, 날짜}>
	private Map<String, String[]> roomNoticeMap = new LinkedHashMap<>();
	// <방 ID, 참여자 목록({아이디, 이름, 상태})>
	private Map<String, List<String[]>> roomMembersMap = new LinkedHashMap<>();
	
	private StatusMenu statusMenu;
	private CardLayout cardLayout;
	private JPanel contentPanel;
	private JPanel profilePanel;
	private NoticePanel noticePanel;
	private JLabel titleLabel;
	
	private JButton userTabBtn;
	private JButton chatTabBtn;
	
	private DefaultListModel<UserItem> userListModel;
	private DefaultListModel<RoomItem> chatRoomListModel;
	
	// 외부 도움(공식문서): Logger 사용
	private static final Logger LOGGER = Logger.getLogger(MainFrame.class.getName());
	// 외부 도움(AI): 로그인 직후 과거 내역 복원 시 1:1 창이 자동 팝업되지 않도록 열린 시각 기록
	private final long openedAt = System.currentTimeMillis();
	
	public MainFrame(ConnectionManager cm, String userId, String userName, String department) {
		this.cm = cm;
		this.myId = userId;
		this.myName = userName;
		this.myDepartment = department;
		
		// 프레임 -> UI 배치 -> 서버 메시지 수신 연결
		initFrame();
		initComponents();
		setupMessageListener();
	}
	
	// 프레임
	private void initFrame() {
		setTitle("SockTalk");
		setSize(400, 680);
		setMinimumSize(new Dimension(360, 560));
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setLocationRelativeTo(null);
		setLayout(new BorderLayout());
	}
	
	// UI 배치
	private void initComponents() {
		JPanel sideBar = new JPanel(new BorderLayout());
		sideBar.setPreferredSize(new Dimension(64, 0));
		sideBar.setBackground(Theme.BG);
		sideBar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.DIVIDER));
		
		JPanel topMenuPanel = new JPanel(new GridLayout(2, 1, 0, 12));
		topMenuPanel.setOpaque(false); // 패널 배경 투명하게
		topMenuPanel.setBorder(BorderFactory.createEmptyBorder(20, 8, 0, 8)); // 안쪽 여백
		
		userTabBtn = createSideBarButton("USER", true);
		chatTabBtn = createSideBarButton("CHAT", false);
		
		userTabBtn.addActionListener(e -> switchTab("USER", "직원"));
		chatTabBtn.addActionListener(e -> switchTab("CHAT", "채팅"));
		
		topMenuPanel.add(userTabBtn);
		topMenuPanel.add(chatTabBtn);
		sideBar.add(topMenuPanel, BorderLayout.NORTH);
		
		JPanel bottomMenuPanel = new JPanel(new GridLayout(1, 1));
		bottomMenuPanel.setOpaque(false);
		bottomMenuPanel.setBorder(BorderFactory.createEmptyBorder(0, 4, 16, 4));
		
		JButton logoutBtn = createLogoutButton();
		logoutBtn.addActionListener(e -> handleLogout());
		
		bottomMenuPanel.add(logoutBtn);
		sideBar.add(bottomMenuPanel, BorderLayout.SOUTH);
		
		noticePanel = new NoticePanel();
		add(noticePanel, BorderLayout.NORTH);
		add(sideBar, BorderLayout.WEST);
		
		JPanel mainContainer = new JPanel(new BorderLayout());
		mainContainer.setBackground(Theme.SURFACE);
		
		JPanel topSection = new JPanel(new BorderLayout());
		topSection.setBackground(Theme.SURFACE);
		
		JPanel headerBar = new JPanel(new BorderLayout());
		headerBar.setBackground(Theme.SURFACE);
		headerBar.setBorder(BorderFactory.createEmptyBorder(18, 18, 12, 18));
		
		titleLabel = new JLabel("직원");
		titleLabel.setFont(new Font(Theme.FONT, Font.BOLD, 18));
		titleLabel.setForeground(Theme.TEXT);
		
		JButton noticeBtn = new JButton("공지 등록");
		noticeBtn.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		noticeBtn.setBackground(Theme.SUB);
		noticeBtn.setForeground(Theme.TEXT);
		noticeBtn.setFocusPainted(false);
		noticeBtn.setBorderPainted(false);
		noticeBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		noticeBtn.addActionListener(e -> handleSetLobbyNotice());
		
		JButton createRoomBtn = new JButton("방 만들기");
		createRoomBtn.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		createRoomBtn.setBackground(Theme.SUB);
		createRoomBtn.setForeground(Theme.TEXT);
		createRoomBtn.setFocusPainted(false);
		createRoomBtn.setBorderPainted(false);
		createRoomBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		createRoomBtn.addActionListener(e -> openCreateRoomDialog());
		
		JPanel headerBtnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
		headerBtnPanel.setOpaque(false);
		headerBtnPanel.add(createRoomBtn);
		headerBtnPanel.add(noticeBtn);
		
		headerBar.add(titleLabel, BorderLayout.WEST);
		headerBar.add(headerBtnPanel, BorderLayout.EAST);
		topSection.add(headerBar, BorderLayout.NORTH);
		
		profilePanel = new JPanel(new BorderLayout(12, 0));
		profilePanel.setBackground(Theme.SURFACE);
		profilePanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.DIVIDER),
                BorderFactory.createEmptyBorder(10, 18, 12, 18)
        ));
		
		AvatarPanel myAvatar = new AvatarPanel(myName.substring(0, 1), Theme.PRIMARY);
		
		JPanel myInfoBox = new JPanel(new GridLayout(2, 1, 0, 2));
		myInfoBox.setOpaque(false);
		JLabel nameLabel = new JLabel(myName);
		nameLabel.setFont(new Font(Theme.FONT, Font.BOLD, 14));
		nameLabel.setForeground(Theme.TEXT_ON_COLOR);
		
		JLabel deptLabel = new JLabel(myDepartment);
		deptLabel.setFont(new Font(Theme.FONT, Font.PLAIN, 12));
		deptLabel.setForeground(Theme.TEXT);
		
		myInfoBox.add(nameLabel);
		myInfoBox.add(deptLabel);
		
		statusMenu = new StatusMenu(cm);
		
		profilePanel.add(myAvatar, BorderLayout.WEST);
		profilePanel.add(myInfoBox, BorderLayout.CENTER);
		profilePanel.add(statusMenu, BorderLayout.EAST);
		
		topSection.add(profilePanel, BorderLayout.SOUTH);		
		mainContainer.add(topSection, BorderLayout.NORTH);
		
		// 외부 도움(공식문서): CardLayout으로 직원 목록("USER")와 채팅 목록("CHAT") 화면 전환
		cardLayout = new CardLayout();
		contentPanel = new JPanel(cardLayout);
		contentPanel.setBackground(Theme.SURFACE);
		
		userListModel = new DefaultListModel<>();
		JList<UserItem> userList = new JList<>(userListModel);
		userList.setBackground(Theme.SURFACE);
		userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		userList.setCellRenderer(new UserListRenderer());
		preventEmptySelection(userList);
		// 외부 도움(공식문서): MouseAdapter로 더블클릭 감지 후 1:1 채팅방 생성 요청
		userList.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2) {
					int index = userList.locationToIndex(e.getPoint());
					if (index != -1 && userList.getCellBounds(index, index).contains(e.getPoint())) {
						UserItem selected = userListModel.getElementAt(index);
						if(!selected.isHeader) {
							requestDirectMessage(selected);
						}
					}
				}
			}
		});
		
		JScrollPane userScroll = new JScrollPane(userList);
		userScroll.setBorder(null);
		userScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		contentPanel.add(userScroll, "USER");
		
		chatRoomListModel = new DefaultListModel<>();
		// 외부 도움(공식문서): 가로 스크롤 없이 화면 폭에 맞춰지도록 getScrollableTracksViewportWidth 오버라이드
		JList<RoomItem> chatRoomList = new JList<>(chatRoomListModel) {
			@Override
			public boolean getScrollableTracksViewportWidth() {
				return true;
			}
		};
		chatRoomList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		chatRoomList.setCellRenderer(new RoomListRenderer());
		chatRoomList.setFixedCellHeight(64);
		chatRoomList.setBackground(Theme.SURFACE);
		preventEmptySelection(chatRoomList);
		chatRoomList.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2) {
					int index = chatRoomList.locationToIndex(e.getPoint());
					if (index != -1 && chatRoomList.getCellBounds(index, index).contains(e.getPoint())) {
						RoomItem selected = chatRoomListModel.getElementAt(index);
						openChatRoom(selected);
					}
				}
			}
		});
		
		JScrollPane chatScroll = new JScrollPane(chatRoomList);
		chatScroll.setBorder(null);
		chatScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		contentPanel.add(chatScroll, "CHAT");
		
		mainContainer.add(contentPanel, BorderLayout.CENTER);
		add(mainContainer, BorderLayout.CENTER);
	}
	
	// 외부 도움(공식문서): MouseAdapter로 빈 공간 클릭시 선택 해제(선택 시 색이 바뀌는 것이 꺼지지 않아 설정)
	private void preventEmptySelection(JList<?> list) {
		list.addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				int index = list.locationToIndex(e.getPoint());
				// 그 항목이 실제로 차지하는 사각형 영역 안에 마우스 클릭 좌표가 들어있는지 검사
				if (index == -1 || !list.getCellBounds(index, index).contains(e.getPoint())) {
					list.clearSelection(); // 항목이 없거나 실제로 칸 바깥을 눌렀다면 선택 상태 해제
				}
			}
		});
	}
	
	// 외부 도움(공식문서, 블로그): getResource() 리소스 로딩 및 아이콘 크기 변환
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
	
	// 외부 도움(블로그): 사이드바 버튼 이미지 삽입 및 탭 스타일 적용
	private JButton createSideBarButton(String type, boolean active) {
		String iconPath = "USER".equals(type) ? "/icons/user.png" : "/icons/chat.png";
		JButton btn = new JButton(loadScaledIcon(iconPath, 24, 24));
				
		btn.setToolTipText("USER".equals(type) ? "직원" : "채팅");
		btn.setFocusPainted(false);
		btn.setBorderPainted(false);
		btn.setContentAreaFilled(true);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		btn.setPreferredSize(new Dimension(48, 46));
		styleTabButton(btn, active);
		return btn;
	}
	
	private JButton createLogoutButton() {
		JButton btn = new JButton(loadScaledIcon("/icons/logout.png", 22, 22));
		btn.setToolTipText("로그아웃");
		btn.setBackground(Theme.SUB);
		btn.setFocusPainted(false); // 버튼 눌렀을 때 주변에 생기는 점선 테두리 제거
		btn.setBorderPainted(false);
		btn.setPreferredSize(new Dimension(56, 30));
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR)); // 마우스 올리면 손가락 모양 커서로 변경
		return btn;
	}
	
	private void handleLogout() {
		int result = JOptionPane.showConfirmDialog(
					this,
					"로그아웃 하시겠습니까?",
					"로그아웃",
					JOptionPane.YES_NO_OPTION
		);
		if (result != JOptionPane.YES_OPTION) {
			return;
		}
		if (cm != null) { // 서버 연결 객체가 있을 때만 로그아웃 가능
			// 리스너를 먼저 해제하지 않고 바로 연결을 끊으면 onDisconnected 반응
			cm.setMessageListener(null);
			cm.send(new Message(Protocol.LOGOUT));
			cm.disconnect();
		}
		
		new LoginFrame(cm).setVisible(true);
		closeAllChatFrames();
		dispose();
	}
	
	// 선택되었는지에 따라 색 변경
	private void styleTabButton(JButton btn, boolean active) {
		if(active) {
			btn.setBackground(Theme.PRIMARY);
			btn.setForeground(Theme.TEXT_ON_COLOR);
		}else {
			btn.setBackground(Theme.BG);
			btn.setForeground(Theme.TEXT);
		}
	}
	
	// 화면 전환
	private void switchTab(String cardName, String title) {
		cardLayout.show(contentPanel, cardName);
		titleLabel.setText(title);
		profilePanel.setVisible("USER".equals(cardName));
		styleTabButton(userTabBtn, "USER".equals(cardName));
		styleTabButton(chatTabBtn, "CHAT".equals(cardName));
	}
	
	// 외부 도움(공식문서): invokeLater와 switch 문장으로 수신 메시지를 타입별로 나눔
	private void setupMessageListener() {
		if (cm == null) {
			return;
		}
		
		cm.setMessageListener(new MessageListener() {
			@Override
			public void onMessage(Message msg) {
				String type = msg.getType();
				SwingUtilities.invokeLater(() -> {
					switch(type) {
						case Protocol.USER_LIST -> handleUserList(msg);
						case Protocol.USER_JOIN -> handleUserJoin(msg);
						case Protocol.USER_LEAVE -> handleUserLeave(msg);
						case Protocol.STATUS_CHANGED -> handleStatusChanged(msg);
						case Protocol.ROOM_LIST -> handleRoomList(msg);
						case Protocol.CHAT -> handleChat(msg);
						case Protocol.LOBBY_NOTICE -> handleLobbyNotice(msg);
						case Protocol.ROOM_CREATED -> handleRoomCreated(msg);
						case Protocol.ROOM_FAIL -> handleRoomFail(msg);
						case Protocol.NOTICE -> handleRoomNotice(msg);
						case Protocol.ROOM_MEMBERS -> handleRoomMembers(msg);
						case Protocol.FILE_NOTICE -> handleFileNotice(msg);
						default -> LOGGER.info("미처리 메시지: " + type);
					}
				});
			}

			@Override
			public void onDisconnected() {
				SwingUtilities.invokeLater(() -> {
					JOptionPane.showMessageDialog(
							MainFrame.this, 
							"서버와의 연결이 끊어졌습니다.", 
							"연결 끊김", 
							JOptionPane.WARNING_MESSAGE
					);
					closeAllChatFrames();
					dispose();
				});
			}
			
		});
	}
	
	// 방 만들기 다이얼로그를 열고 그 결과에 따라 DM 또는 GROUP 생성 요청 전송
	private void openCreateRoomDialog() {
		List<String[]> members = new ArrayList<>();
		List<UserItem> sorted = new ArrayList<>(userMap.values());
		// 외부 도움(공식문서): 내 부서 우선 -> 부서명 -> 이름 순 정렬
		sorted.sort(Comparator.comparing((UserItem u) -> !u.dept.equals(myDepartment))
				.thenComparing(u -> u.dept)
				.thenComparing(u -> u.name));
		for (UserItem u : sorted) {
			members.add(new String[] { u.id, u.name, u.dept });
		}
		
		CreateRoomDialog dialog = new CreateRoomDialog(this, members, new CreateRoomDialog.CreateRoomCallback() {
			@Override
			public void onCreateDm(String targetId, String targetName) {
				if (cm != null && cm.isConnected()) {
					pendingDmTargetName = targetName;
					cm.send(new Message(Protocol.ROOM_CREATE, "DM", "", "1", targetId));
				}
			}
			
			@Override
			public void onCreateGroup(String roomName, List<String> memberIds) {
				if (cm != null && cm.isConnected()) {
					List<String> fields = new ArrayList<>();
					fields.add("GROUP");
					fields.add(roomName);
					fields.add(String.valueOf(memberIds.size()));
					fields.addAll(memberIds);
					pendingGroupCreate = true;
					cm.send(new Message(Protocol.ROOM_CREATE, fields.toArray(new String[0])));
				}
			}
		});
		dialog.setVisible(true);
	}
	
	// 전체 접속자 목록 수신
	// USER_LIST|n|(아이디|이름|부서|상태)xn
	private void handleUserList(Message msg) {
		if (msg.size() < 1) {
			return;
		}
		try {
			int n = Integer.parseInt(msg.get(0)); // 총 직원 수
			userMap.clear(); // 전체 목록을 새로 받았으니 기존 맵에 있는 데이터 정리
			for (int i = 0; i < n; i++) {
				int base = 1 + i * 4;
				if (base + 3 >= msg.size()) {
					break;
				}
				String id = msg.get(base);
				String name = msg.get(base + 1);
				String dept = msg.get(base + 2);
				String status = msg.get(base + 3);
				// 내 정보는 따로 표시하고 있으니 다른 직원들만 맵에 저장
				if(!id.equals(myId)) {
					userMap.put(id, new UserItem(id, name, dept, status));
				}
			}
			refreshUserList(); // 화면 리스트 갱신
		}catch (NumberFormatException e) {
			LOGGER.warning("USER_LIST 파싱 오류: " + e.getMessage());
		}
	}
	
	// 새 직원 접속 처리
	// USER_JOIN|아이디|이름|부서|상태
	private void handleUserJoin(Message msg) {
		if (msg.size() < 4) {
			return;
		}
		String id = msg.get(0);
		if(id.equals(myId)) {
			return;
		}
		userMap.put(id, new UserItem(id, msg.get(1), msg.get(2), msg.get(3)));
		refreshUserList();
	}
	
	// 직원 퇴장 처리
	private void handleUserLeave(Message msg) {
		if (msg.size() < 1) {
			LOGGER.warning("USER_LEAVE 필드 부족: " + msg.size());
			return;
		}
		
		String id = msg.get(0);
		UserItem user = userMap.get(id);
		if(user != null) {
			user.status = "OFFLINE";
			refreshUserList();
		}
	}
	
	// 직원 활동 상태 변경 처리
	// STATUS_CHANGED|아이디|상태
	private void handleStatusChanged(Message msg) {
		if(msg.size() < 2) {
			return;
		}
		String id = msg.get(0);
		String status = msg.get(1);
		UserItem user = userMap.get(id);
		if(user != null) {
			user.status = status;
			refreshUserList();
		}
	}
	
	// 화면 갱신
	private void refreshUserList() {
		userListModel.clear();
		// 맵은 자체 정렬이 되지 않으므로 UserItem만 뽑아서 ArrayList에 담기
		List<UserItem> sorted = new ArrayList<>(userMap.values());
		// 외부 도움(공식문서): 내 부서 우선 -> 부서명 -> 이름 순 정렬
		sorted.sort(Comparator
				.comparing((UserItem u) -> !u.dept.equals(myDepartment)) // 오름차순 시 false가 true 앞
				.thenComparing(u -> u.dept) // 다른 부서들끼리 부서명 가나다순으로 정렬
				.thenComparing(u -> u.name)); // 같은 부서 안에서는 직원 이름 가나다순으로 정렬
		
		String currentDept = null;
		for(UserItem u : sorted) {
			if(!u.dept.equals(currentDept)) {
				currentDept = u.dept;
				userListModel.addElement(UserItem.header(currentDept));
			}
			userListModel.addElement(u);
		}
	}
	
	// 외부 도움(공식문서): 이미 열린 방은 포커스만 이동, 새 창은 WindowAdapter로 닫힐 때 맵에서 제거
	private void openChatRoom(RoomItem room) {
		ChatFrame existing = openChatFrames.get(room.id);
		if(existing != null) {
			existing.toFront();
			existing.requestFocus();
			return;
		}
		
		ChatFrame chatFrame = new ChatFrame(cm, room.id, room.title, room.type, myId);
		chatFrame.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosed(WindowEvent e) {
				openChatFrames.remove(room.id);
			}
		});
		
		List<ChatRecord> history = chatHistoryMap.get(room.id);
		if (history != null) {
			for (ChatRecord r : history) {
				if (r.isFile) {
					chatFrame.appendFileMessage(r.senderId, r.senderName, r.time, r.fileId, r.fileName, r.fileSize);
				} else {
					chatFrame.appendMessage(r.senderId, r.senderName, r.time, r.content);
				}
			}
		}
		
		String[] notice = roomNoticeMap.get(room.id);
		if (notice!= null) {
			chatFrame.setRoomNotice(notice[0], notice[1]);
		}
		
		List<String[]> members = roomMembersMap.get(room.id);
		if (members != null) {
			chatFrame.updateMembers(members);
		}
		
		chatFrame.setOnLeaveRoom(() -> {
			chatHistoryMap.remove(room.id);
			roomNoticeMap.remove(room.id);
			roomMembersMap.remove(room.id);
		});
		
		openChatFrames.put(room.id, chatFrame);
		chatFrame.setVisible(true);
	}
	
	private void closeAllChatFrames() {
		for(ChatFrame frame : new ArrayList<>(openChatFrames.values())) {
			frame.dispose();
		}
		openChatFrames.clear();
	}
	
	// [부서] 이름 형식
	public static String formatDisplayName(String dept, String name) {
		if (dept != null && !dept.isEmpty()) {
			return "[" + dept + "] " + name;
		}
		return name;
	}
	
	private String displayName(String id) {
		if (id == null) {
			return "";
		}
		
		if (id.equals(myId)) {
			return formatDisplayName(myDepartment, myName);
		}
		UserItem user = userMap.get(id);
		if (user != null) {
			return formatDisplayName(user.dept, user.name);
		}
		return id;
	}
	// 채팅방 제목
	private String resolveRoomTitle(String roomName, String roomType) {
		if ("DM".equals(roomType)) {
			return displayName(roomName);
		}
		return roomName;
	}
	
	// 참여 중인 방 목록 수신
	// ROOM_LIST|n|(방ID|이름|종류)*n
	private void handleRoomList(Message msg) {
		if (msg.size() < 1) {
			return;
		}
		
		try {
			Map<String, RoomItem> prevRooms = new LinkedHashMap<>(roomMap);
			int n = Integer.parseInt(msg.get(0));
			roomMap.clear();
			for (int i = 0; i < n; i++) {
				int base = 1 + i * 3;
				if  (base + 2 >= msg.size()) {
					break;
				}
				String roomId = msg.get(base);
				String roomType = msg.get(base + 2);
				String roomName = resolveRoomTitle(msg.get(base + 1), roomType);
				RoomItem prev = prevRooms.get(roomId);
				String lastMsg = (prev != null) ? prev.lastMsg : "";
				String time = (prev != null) ? prev.time : "";
				roomMap.put(roomId, new RoomItem(roomId, roomType, roomName, lastMsg, time));
			}
			refreshRoomList();
		}catch (NumberFormatException e) {
			LOGGER.warning("ROOM_LIST 파싱 오류: " + e.getMessage());
		}
	}
	
	// 1:1 채팅방 요청
	// ROOM_CREATED|DM|1|상대아이디
	private void requestDirectMessage(UserItem target) {
		if (cm == null || !cm.isConnected()) {
			return;
		}
		pendingDmTargetName = target.name;
		
		cm.send(new Message(Protocol.ROOM_CREATE, "DM", "", "1", target.id));
	}
	
	// 방 생성 완료 수신
	// ROOM_CREATED|방ID|이름|종류
	private void handleRoomCreated(Message msg) {
		if (msg.size() < 3) {
			LOGGER.warning("ROOM_CREATED 필드 부족: " + msg.size());
			return;
		}
		String roomId = msg.get(0);
		String roomType = msg.get(2);
		String roomName = resolveRoomTitle(msg.get(1), roomType);
	
		// 이미 목록에 있는 방(기존 1:1 재입장 등)이면 마지막 메시지 유지
		RoomItem room = roomMap.get(roomId);
		if (room == null) {
			room = new RoomItem(roomId, roomType, roomName, "", "");
			roomMap.put(roomId, room);
			refreshRoomList();
		}
		
		// 내가 더블클릭해서 요청한 1:1 방이면 바로 대화 창 열기
		if (pendingDmTargetName != null && "DM".equals(roomType)) {
			pendingDmTargetName = null;
			openChatRoom(room);
		}
		
		if (pendingGroupCreate && "GROUP".equals(roomType)) {
			pendingGroupCreate = false;
			openChatRoom(room);
		}
	}
	
	// 방 생성 실패 수신
	// ROOM_FAIL|사유
	private void handleRoomFail(Message msg) {
		pendingDmTargetName = null;
		pendingGroupCreate = false;
		String reason = (msg.size() > 0 && !msg.get(0).isEmpty())
				? msg.get(0) : "채팅방을 생성할 수 없습니다.";
		JOptionPane.showMessageDialog(this, reason, "채팅방 생성 실패", JOptionPane.WARNING_MESSAGE);
	}
	
	// 채팅 수신
	// CHAT|방ID|송신자ID|시간|내용
	private void handleChat(Message msg) {
		if(msg.size() < 4) {
			LOGGER.warning("CHAT 필드 부족: " + msg.size());
			return;
		}
		
		String roomId = msg.get(0);
		String senderId = msg.get(1);
		String time = msg.get(2);
		String content = msg.get(3);
		
		RoomItem room = roomMap.get(roomId);
		String senderName = displayName(senderId);
		
		// 외부 도움(AI): computeIfAbsent로 대화 내역 누적 및 실시간 1:1 메시지 수신 시 상대방 대화창 자동 열기
		chatHistoryMap.computeIfAbsent(roomId, k -> new ArrayList<>()).add(new ChatRecord(senderId, senderName, time, content));
		if (room != null) {
			room.lastMsg = EmoticonManager.isEmoticonMessage(content) ? "[이모티콘]" : content;
			room.time = time;
			refreshRoomList();
		}
		
		ChatFrame frame = openChatFrames.get(roomId);
		if(frame != null) {
			frame.appendMessage(senderId, senderName, time, content);
		} else if (room != null && "DM".equals(room.type) && !senderId.equals(myId)
				&& System.currentTimeMillis() - openedAt > 1000) {
			openChatRoom(room);
		}
	}
	
	// 파일 알림 수신
	// FILE_NOTICE|방ID|송신자ID|시간|파일ID|파일명|크기
	private void handleFileNotice(Message msg) {
		if (msg.size() < 6) {
			LOGGER.warning("FILE_NOTICE 필드 부족: " + msg.size());
			return;
		}
		String roomId = msg.get(0);
		String senderId = msg.get(1);
		String time = msg.get(2);
		String fileId = msg.get(3);
		String fileName = msg.get(4);
		long fileSize;
		try {
			fileSize = Long.parseLong(msg.get(5));
		}catch(NumberFormatException e) {
			LOGGER.warning("FILE_NOTICE 크기 파싱 오류: " + e.getMessage());
			return;
		}
		
		RoomItem room = roomMap.get(roomId);
		String senderName = displayName(senderId);
		
		// 외부 도움(AI): computeIfAbsent로 파일 내역 누적 및 실시간 1:1 파일 수신 시 상대방 대화창 자동 열기
		chatHistoryMap.computeIfAbsent(roomId, k -> new ArrayList<>())
				.add(ChatRecord.file(senderId, senderName, time, fileId, fileName, fileSize));
		
		if (room != null) {
			room.lastMsg = "[파일] " + fileName;
			room.time = time;
			refreshRoomList();
		}
		
		ChatFrame frame = openChatFrames.get(roomId);
		if (frame != null) {
			frame.appendFileMessage(senderId, senderName, time, fileId, fileName, fileSize);
		}else if (room != null && "DM".equals(room.type) && !senderId.equals(myId) 
				&& System.currentTimeMillis() - openedAt > 1000) {
			openChatRoom(room);
		}
	}
	
	// 로비 공지 수신
	// LOBBY_NOTICE|게시자ID|내용
	private void handleLobbyNotice(Message msg) {
		if (msg.size() < 2) {
			LOGGER.warning("LOBBY_NOTICE 필드 부족: " + msg.size());
			return;
		}
		String content = msg.get(1);
		// 외부 도움(공식문서): LocalDate/DateTimeFormatter로 로비 공지 날짜 포맷 지정
		String dateText = (msg.size() >= 3 && !msg.get(2).isEmpty())
				? msg.get(2) : LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd"));
		noticePanel.setNotice(content, dateText);
	}
	
	// 로비 공지 등록, 수정, 삭제
	// LOBBY_NOTICE_SET|내용(빈칸 = 삭제)
	private void handleSetLobbyNotice() {
		String input = (String) JOptionPane.showInputDialog(
				this,
				"로비 공지 내용을 입력하세요.",
				"로비 공지",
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
			// 기존 공지가 없을 때 빈 칸으로 확인을 누른 경우 아무것도 보내지 않음
			if (noticePanel.getCurrentContent().isEmpty()) {
				return;
			}
			int confirm = JOptionPane.showConfirmDialog(
					this,
					"현재 공지를 삭제하시겠습니까?",
					"공지 삭제",
					JOptionPane.YES_NO_OPTION
			);
			if (confirm != JOptionPane.YES_OPTION) {
				return;
			}
		}
		
		if (cm != null && cm.isConnected()) {
			cm.send(new Message(Protocol.LOBBY_NOTICE_SET, trimmed));
		}
	}
	
	// 방 공지 수신
	// NOTICE|방 ID|게시자 ID|내용
	private void handleRoomNotice(Message msg) {
		if (msg.size() < 3) {
			LOGGER.warning("NOTICE 필드 부족: " + msg.size());
			return;
		}
		String roomId = msg.get(0);
		String content = msg.get(2);
		// 외부 도움(공식문서): LocalDate/DateTimeFormatter로 방 공지 날짜 포맷 지정
		String dateText = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy.MM.dd"));
		
		if (content.trim().isEmpty()) {
			roomNoticeMap.remove(roomId);
		}else {
			roomNoticeMap.put(roomId, new String[] { content, dateText });
		}
		
		ChatFrame frame = openChatFrames.get(roomId);
		if (frame != null) {
			frame.setRoomNotice(content, dateText);
		}
	}
	
	// 방 참여자 목록 수신
	// ROOM_MEMBERS|방ID|n|(아이디|이름|상태)xn
	private void handleRoomMembers(Message msg) {
		if (msg.size() < 2) {
			LOGGER.warning("ROOM_MEMBERS 필드 부족: " + msg.size());
			return;
		}
		try {
			String roomId = msg.get(0);
			int n = Integer.parseInt(msg.get(1));
			List<String[]> members = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				int base = 2 + i * 3;
				if (base + 2 >= msg.size()) {
					break;
				}
				String memberId = msg.get(base);
				String memberName = displayName(memberId);
				if (memberName.equals(memberId) && !msg.get(base + 1).isEmpty()) {
					memberName = msg.get(base + 1);
				}
				members.add(new String[] { memberId, memberName, msg.get(base + 2) });
			}
			roomMembersMap.put(roomId, members);
			
			ChatFrame frame = openChatFrames.get(roomId);
			if (frame != null) {
				frame.updateMembers(members);
			}
		}catch (NumberFormatException e) {
			LOGGER.warning("ROOM_MEMBERS 파싱 오류: " + e.getMessage());
		}
	}
	
	private void refreshRoomList() {
		chatRoomListModel.clear();
		for(RoomItem room : roomMap.values()) {
			chatRoomListModel.addElement(room);
		}
	}
	
	// 데이터 모음
	private static class UserItem{
		String id, name, dept, status;
		boolean isHeader;
		
		UserItem(String id, String name, String dept, String status){
			this.id = id;
			this.name = name;
			this.dept = dept;
			this.status = status;
			this.isHeader = false;
		}
		
		// 부서 구분
		static UserItem header(String dept) {
			UserItem item = new UserItem("", "", dept, "");
			item.isHeader = true;
			return item;
		}
	}

	// 데이터 모음
	private static class RoomItem{
		// 방 종류, 방 제목, 마지막 메시지, 시간
		String id, type, title, lastMsg, time;
		RoomItem(String id, String type, String title, String lastMsg, String time){
			this.id = id;
			this.type = type;
			this.title = title;
			this.lastMsg = lastMsg;
			this.time = time;
		}
	}
	
	private static class ChatRecord {
		// 보낸 사람 ID, 보낸 사람 이름, 시간, 내용
		String senderId, senderName, time, content;
		boolean isFile;
		String fileId, fileName;
		long fileSize;
		
		ChatRecord(String senderId, String senderName, String time, String content){
			this.senderId = senderId;
			this.senderName = senderName;
			this.time = time;
			this.content = content;
		}
		
		static ChatRecord file(String senderId, String senderName, String time, String fileId, String fileName, long fileSize) {
			ChatRecord r = new ChatRecord(senderId, senderName, time, "");
			r.isFile = true;
			r.fileId = fileId;
			r.fileName = fileName;
			r.fileSize = fileSize;
			return r;
		}
	}
	
	// 외부 도움(AI): Graphics2D와 RenderingHints(안티앨리어싱)로 둥근 사각형 이니셜 아바타 그리기
	private static class AvatarPanel extends JPanel{
		private final String initial;
		private final Color bgColor;
		
		AvatarPanel(String initial, Color bgColor){
			this.initial = initial;
			this.bgColor = bgColor;
			setPreferredSize(new Dimension(38, 38));
			setOpaque(false);
		}
		
		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(bgColor);
			g2.fillRoundRect(0, 2, 34, 34, 14, 14);
			g2.setColor(Theme.TEXT_ON_COLOR);
			g2.setFont(new Font(Theme.FONT, Font.BOLD, 14));
			// 현재 폰트로 글자를 그렸을 때 가로 폭이 몇 px인지 미리 측정
			int strW = g2.getFontMetrics().stringWidth(initial);
			g2.drawString(initial, (34 - strW) / 2, 24);
			g2.dispose();
		}
	}
	
	// 외부 도움(공식문서): DefaultListCellRenderer로 부서 헤더와 직원 행(아바타, 상태색) 그리기
	private static class UserListRenderer extends DefaultListCellRenderer{
		@Override
		public Component getListCellRendererComponent(
				JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
			UserItem item = (UserItem) value;
			
			if(item.isHeader) {
				JPanel header = new JPanel(new BorderLayout());
				header.setBackground(Theme.SURFACE);
				if (index > 0) {
					header.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.DIVIDER));
				}
				JLabel lbl = new JLabel(item.dept);
				lbl.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
				lbl.setForeground(Theme.TEXT_MUTED);
				lbl.setBorder(BorderFactory.createEmptyBorder(8, 18, 4, 18));
				header.add(lbl, BorderLayout.WEST);
				return header;
			}
			// 직원 한 줄을 담는 패널
			JPanel row = new JPanel(new BorderLayout(12, 0));
			row.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
			row.setBackground(isSelected ? Theme.SUB : Theme.SURFACE);
			
			AvatarPanel avatar = new AvatarPanel(item.name.substring(0, 1), Theme.PRIMARY);
			
			JLabel nameLbl = new JLabel(item.name);
			nameLbl.setFont(new Font(Theme.FONT, Font.BOLD, 13));
			nameLbl.setForeground(Theme.TEXT);
			
			String statusText;
			Color statusColor;
			switch (item.status) {
				case "AVAILABLE" -> { 
					statusText = "대화가능"; 
					statusColor = Theme.STATUS_AVAILABLE; 
				}
				case "AWAY" -> { 
					statusText = "자리비움"; 
					statusColor = Theme.STATUS_AWAY; 
				}
				case "BUSY" -> { 
					statusText = "다른용무중"; 
					statusColor = Theme.STATUS_BUSY; 
				}
				case "DND" -> { 
					statusText = "방해금지"; 
					statusColor = Theme.STATUS_DND; 
				}
				default -> {
					statusText = "오프라인"; 
					statusColor = Theme.STATUS_OFFLINE; 
				}
			}
			
			JLabel statusLbl = new JLabel(statusText);
			statusLbl.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
			statusLbl.setForeground(statusColor);
			
			row.add(avatar, BorderLayout.WEST);
			row.add(nameLbl, BorderLayout.CENTER);
			row.add(statusLbl, BorderLayout.EAST);
			return row;
		}
	}
	
	// 외부 도움(공식문서): DefaultListCellRenderer로 방 배지, 제목, 최근 메시지, 시간 그리기
	private static class RoomListRenderer extends DefaultListCellRenderer{
		@Override
		public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
			RoomItem item = (RoomItem) value;
			JPanel row = new JPanel(new BorderLayout(12, 0));
			row.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
			row.setBackground(isSelected ? Theme.SUB : Theme.SURFACE);
			
			Color badgeColor = "DEPT".equals(item.type) ? Theme.ACCENT 
					: "GROUP".equals(item.type) ? Theme.PRIMARY
					: Theme.SUB;
			
			String baseTitle = item.title;
			if (baseTitle != null && baseTitle.contains("] ")) {
				baseTitle = baseTitle.substring(baseTitle.indexOf("] ") + 2);
			}
			
			String initial = (baseTitle != null && !baseTitle.isEmpty()) ? baseTitle.substring(0, 1) : "";
			AvatarPanel avatar = new AvatarPanel(initial, badgeColor);
			
			JPanel centerBox = new JPanel(new GridLayout(2, 1, 0, 2));
			centerBox.setOpaque(false);
			
			JLabel titleLbl = new JLabel(item.title);
			titleLbl.setFont(new Font(Theme.FONT, Font.BOLD, 13));
			titleLbl.setForeground(Theme.TEXT);
			
			JLabel msgLbl = new JLabel(item.lastMsg);
			msgLbl.setFont(new Font(Theme.FONT, Font.PLAIN, 12));
			msgLbl.setForeground(Theme.TEXT);
			
			centerBox.add(titleLbl);
			centerBox.add(msgLbl);
			
			JLabel timeLbl = new JLabel(item.time, SwingConstants.RIGHT);
			timeLbl.setFont(new Font(Theme.FONT, Font.PLAIN, 10));
			timeLbl.setForeground(Theme.TEXT);
			timeLbl.setVerticalAlignment(SwingConstants.TOP);
			
			row.add(avatar, BorderLayout.WEST);
			row.add(centerBox, BorderLayout.CENTER);
			row.add(timeLbl, BorderLayout.EAST);
			return row;
		}
	}
}
