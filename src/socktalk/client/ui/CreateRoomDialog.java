package socktalk.client.ui;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import socktalk.client.Theme;

// 외부 도움(공식문서): 모달 JDialog, BoxLayout, JCheckBox로 채팅방 생성 다이얼로그 구성
public class CreateRoomDialog extends JDialog{
	// 다이얼로그가 소켓에 직접 의존하지 않도록 MainFrame으로 선택 결과만 전달하는 콜백
	public interface CreateRoomCallback{
		void onCreateDm(String targetId, String targetName);
		void onCreateGroup(String roomName, List<String> memberIds);
	}
	
	private final List<String[]> members;
	private final CreateRoomCallback callback;
	
	private JTextField roomNameField;
	private JLabel guideLabel;
	private JButton createBtn;
	// 외부 도움(공식문서): 체크박스 표시 순서를 유지하기 위해 LinkedHashMap 사용
	private final Map<JCheckBox, String[]> checkBoxMap = new LinkedHashMap<>();
	
	public CreateRoomDialog(JFrame owner, List<String[]> members, CreateRoomCallback callback) {
		super(owner, "방 만들기", true);
		this.members = members;
		this.callback = callback;
		
		initDialog();
		initComponents();
		updateState();
	}
	
	private void initDialog() {
		setSize(340, 460);
		setMinimumSize(new Dimension(300, 380));
		setLocationRelativeTo(getOwner());
		setLayout(new BorderLayout());
	}
	
	private void initComponents() {
		// 방 이름 + 안내 문구
		JPanel topPanel = new JPanel(new BorderLayout(0, 6));
		topPanel.setBackground(Theme.SURFACE);
		topPanel.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
				BorderFactory.createEmptyBorder(14, 16, 12, 16)
		));
		
		JLabel nameLabel = new JLabel("방 이름(그룹 채팅 시 필수)");
		nameLabel.setFont(new Font(Theme.FONT, Font.BOLD, 12));
		nameLabel.setForeground(Theme.TEXT);
		
		roomNameField = new JTextField();
		roomNameField.setFont(new Font(Theme.FONT, Font.PLAIN, 13));
		roomNameField.setForeground(Theme.TEXT);
		roomNameField.setPreferredSize(new Dimension(0, 32));
		// 외부 도움(공식문서): DocumentListener로 방 이름 변화를 실시간으로 감지해 버튼 활성화
		roomNameField.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				updateState();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				updateState();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				updateState();
			}
			
		});
		
		guideLabel = new JLabel("초대할 직원을 선택하세요.");
		guideLabel.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		guideLabel.setForeground(Theme.TEXT_MUTED);
		
		topPanel.add(nameLabel, BorderLayout.NORTH);
		topPanel.add(roomNameField, BorderLayout.CENTER);
		topPanel.add(guideLabel, BorderLayout.SOUTH);
		add(topPanel, BorderLayout.NORTH);
		
		// 초대할 직원 체크박스 목록
		JPanel listPanel = new JPanel();
		listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
		listPanel.setBackground(Theme.SURFACE);
		listPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
		
		for (String[] member : members) {
			String label = MainFrame.formatDisplayName(member[2], member[1]);
			JCheckBox cb = new JCheckBox(label);
			cb.setFont(new Font(Theme.FONT, Font.PLAIN, 13));
			cb.setForeground(Theme.TEXT);
			cb.setBackground(Theme.SURFACE);
			cb.setFocusPainted(false);
			cb.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
			cb.addActionListener(e -> updateState());
			
			checkBoxMap.put(cb, member);
			listPanel.add(cb);
		}
		
		JScrollPane scrollPane = new JScrollPane(listPanel);
		scrollPane.setBorder(null);
		scrollPane.getVerticalScrollBar().setUnitIncrement(16);
		add(scrollPane, BorderLayout.CENTER);
		
		// 취소 / 만들기 버튼
		JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
		bottomPanel.setBackground(Theme.SURFACE);
		bottomPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.DIVIDER));
		
		JButton cancelBtn = new JButton("취소");
		cancelBtn.setFont(new Font(Theme.FONT, Font.PLAIN, 12));
		cancelBtn.setBackground(Theme.BG);
		cancelBtn.setForeground(Theme.TEXT);
		cancelBtn.setFocusPainted(false);
		cancelBtn.setBorderPainted(false);
		cancelBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		cancelBtn.addActionListener(e -> dispose());
		
		createBtn = new JButton("만들기");
		createBtn.setFont(new Font(Theme.FONT, Font.BOLD, 12));
		createBtn.setBackground(Theme.PRIMARY);
		createBtn.setForeground(Theme.TEXT_ON_COLOR);
		createBtn.setFocusPainted(false);
		createBtn.setBorderPainted(false);
		createBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		createBtn.addActionListener(e -> handleCreate());
		
		bottomPanel.add(cancelBtn);
		bottomPanel.add(createBtn);
		add(bottomPanel, BorderLayout.SOUTH);
	}
	
	// 현재 체크된 직원 목록 반환
	private List<String[]> getSelectedMembers(){
		List<String[]> selected = new ArrayList<>();
		for (Map.Entry<JCheckBox, String[]> entry : checkBoxMap.entrySet()) {
			if(entry.getKey().isSelected()) {
				selected.add(entry.getValue());
			}
		}
		return selected;
	}
	
	// 선택 인원(0명 비활성화, 1명 1:1 채팅, 2명 이상 그룹채팅)에 따라 입력칸과 버튼 상태 활성화
	private void updateState() {
		int count = getSelectedMembers().size();
		if (count == 0) {
			roomNameField.setEnabled(false);
			guideLabel.setText("초대할 직원을 선택하세요.");
			createBtn.setText("만들기");
			createBtn.setEnabled(false);
		}else if (count == 1) {
			roomNameField.setEnabled(false);
			guideLabel.setText("1명 선택 시 1:1 채팅으로 시작됩니다.");
			createBtn.setText("1:1 시작");
			createBtn.setEnabled(true);
		}else {
			roomNameField.setEnabled(true);
			guideLabel.setText(count + "명과 그룹 채팅방을 만듭니다.");
			createBtn.setText("만들기");
			createBtn.setEnabled(!roomNameField.getText().trim().isEmpty());
		}
	}
	
	// 선택 인원에 따라 DM 또는 GROUP 콜백을 호출하고 다이얼로그 닫기
	private void handleCreate() {
		List<String[]> selected = getSelectedMembers();
		if (selected.isEmpty()) {
			return;
		}
		if (selected.size() == 1) {
			String[] target = selected.get(0);
			callback.onCreateDm(target[0], target[1]);
		}else {
			String roomName = roomNameField.getText().trim();
			if(roomName.isEmpty()) {
				return;
			}
			List<String> ids = new ArrayList<>();
			for (String[] m : selected) {
				ids.add(m[0]);
			}
			callback.onCreateGroup(roomName, ids);
		}
		dispose();
	}
}
