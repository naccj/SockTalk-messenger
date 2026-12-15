package socktalk.client.ui.component;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Image;
import java.net.URL;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import socktalk.client.Theme;

// 모든 화면에서 공용으로 사용하는 공지 패널(접기, 펼치기 가능)
public class NoticePanel extends JPanel{
	private JPanel expandedPanel;
	private JPanel collapsedPanel;
	private JTextArea contentArea;
	private JLabel dateLabel;
	
	private String currentContent = "";
	
	// 외부 도움(공식문서): BoxLayout과 BorderFactory 테두리로 펼침/접힘 영역 구성
	public NoticePanel() {
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBackground(Theme.SURFACE);
		
		// 공지 펼침
		expandedPanel = new JPanel(new BorderLayout(10, 0));
		expandedPanel.setBackground(Theme.SURFACE);
		expandedPanel.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
				BorderFactory.createEmptyBorder(10, 14, 10, 14)
		));
		
		JPanel textPanel = new JPanel(new BorderLayout(0, 4));
		textPanel.setOpaque(false);
		
		contentArea = new JTextArea();
		contentArea.setEditable(false);
		contentArea.setFocusable(false);
		contentArea.setOpaque(false);
		contentArea.setLineWrap(true);
		contentArea.setWrapStyleWord(true);
		contentArea.setFont(new Font(Theme.FONT, Font.BOLD, 12));
		contentArea.setForeground(Theme.TEXT);
		
		dateLabel = new JLabel();
		dateLabel.setFont(new Font(Theme.FONT, Font.PLAIN, 10));
		dateLabel.setForeground(Theme.TEXT_MUTED);
		
		textPanel.add(contentArea, BorderLayout.CENTER);
		textPanel.add(dateLabel, BorderLayout.SOUTH);
		
		JButton collapseBtn = new JButton(loadScaledIcon("/icons/up_triangle.png", 14, 14));
		collapseBtn.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		collapseBtn.setBackground(Theme.SUB);
		collapseBtn.setForeground(Theme.TEXT);
		collapseBtn.setFocusPainted(false);
		collapseBtn.setBorderPainted(false);
		collapseBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		collapseBtn.addActionListener(e -> setCollapsed(true));
		
		JPanel rightBox = new JPanel(new BorderLayout());
		rightBox.setOpaque(false);
		rightBox.add(collapseBtn, BorderLayout.NORTH);
		
		expandedPanel.add(textPanel, BorderLayout.CENTER);
		expandedPanel.add(rightBox, BorderLayout.EAST);
		
		// 접힌 공지
		collapsedPanel = new JPanel(new BorderLayout());
		collapsedPanel.setBackground(Theme.SURFACE);
		collapsedPanel.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.DIVIDER),
				BorderFactory.createEmptyBorder(6, 14, 6, 14)
		));
		
		JLabel noticeLbl = new JLabel("공지");
		noticeLbl.setFont(new Font(Theme.FONT, Font.BOLD, 12));
		noticeLbl.setForeground(Theme.TEXT);
		
		JButton expandBtn = new JButton(loadScaledIcon("/icons/down_triangle.png", 14, 14));
		expandBtn.setBackground(Theme.SUB);
		expandBtn.setFocusPainted(false);
		expandBtn.setBorderPainted(false);
		expandBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		expandBtn.addActionListener(e -> setCollapsed(false));
		
		collapsedPanel.add(noticeLbl, BorderLayout.WEST);
		collapsedPanel.add(expandBtn, BorderLayout.EAST);
		collapsedPanel.setVisible(false);
		
		add(expandedPanel);
		add(collapsedPanel);
		// 초기 상태(공지 x)
		setVisible(false);
	}
	
	// 서버에서 받은 공지 반영: 내용이 비어있으면 공지 삭제로 보고 패널 전체를 숨김
	public void setNotice(String content, String dateText) {
		if (content == null || content.trim().isEmpty()) {
			this.currentContent = "";
			setVisible(false);
			revalidate();
			repaint();
			return;
		}
		
		this.currentContent = content;
		contentArea.setText(content);
		dateLabel.setText(dateText);
		
		setVisible(true);
		setCollapsed(false);
	}
	
	// 공지 수정 다이얼로그의 기본 입력값으로 채우기 위해 공지 원문 반환
	public String getCurrentContent() {
		return currentContent;
	}
	
	// 펼침/접힘 패널의 표시 상태를 반대로 전환하고 레이아웃을 다시 계산
	private void setCollapsed(boolean collapsed) {
		expandedPanel.setVisible(!collapsed);
		collapsedPanel.setVisible(collapsed);
		revalidate();
		repaint();
	}
	
	// 외부 도움(블로그): getResource() 리소스 로딩 및 버튼 아이콘 크기 변환
	private ImageIcon loadScaledIcon(String path, int width, int height) {
		URL imgUrl = getClass().getResource(path);
		if (imgUrl == null) {
			return null;
		}
		
		ImageIcon origin = new ImageIcon(imgUrl);
		Image scaled = origin.getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
		return new ImageIcon(scaled);
	}
	
	
}
