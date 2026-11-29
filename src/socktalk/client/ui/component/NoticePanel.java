package socktalk.client.ui.component;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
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

public class NoticePanel extends JPanel{
	private JPanel expandedPanel;
	private JPanel collapsedPanel;
	private JTextArea contentArea;
	private JLabel dateLabel;
	
	private String currentContent = "";
	private boolean collapsed = false;
	
	public NoticePanel() {
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBackground(Theme.BG);
		
		// 공지 펼침
		expandedPanel = new JPanel(new BorderLayout(10, 0));
		expandedPanel.setBackground(Color.WHITE);
		expandedPanel.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.ACCENT),
				BorderFactory.createEmptyBorder(10, 14, 10, 14)
		));
		
		JLabel iconLabel = createNoticeBadge();
		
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
		dateLabel.setForeground(Theme.TEXT);
		
		textPanel.add(contentArea, BorderLayout.CENTER);
		textPanel.add(dateLabel, BorderLayout.SOUTH);
		
		JButton collapseBtn = new JButton("접기");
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
		
		expandedPanel.add(iconLabel, BorderLayout.WEST);
		expandedPanel.add(textPanel, BorderLayout.CENTER);
		expandedPanel.add(rightBox, BorderLayout.EAST);
		
		// 접힌 공지
		collapsedPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 6));
		collapsedPanel.setBackground(Theme.BG);
		collapsedPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.SUB));
		
		JButton expandBtn = createExpandButton();
		expandBtn.addActionListener(e -> setCollapsed(false));
		collapsedPanel.add(expandBtn);
		collapsedPanel.setVisible(false);
		
		add(expandedPanel);
		add(collapsedPanel);
		
		// 초기 상태(공지 x)
		setVisible(false);
	}
	
	public void setNotice(String content, String dateText) {
		if (content == null | content.trim().isEmpty()) {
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
	
	public String getCurrentContent() {
		return currentContent;
	}
	
	private void setCollapsed(boolean collapsed) {
		this.collapsed = collapsed;
		expandedPanel.setVisible(!collapsed);
		collapsedPanel.setVisible(collapsed);
		revalidate();
		repaint();
	}
	
	private JLabel createNoticeBadge() {
		ImageIcon icon = loadScaledIcon("/images/notice.png", 18, 18);
		if (icon != null) {
			JLabel lbl = new JLabel(icon);
			lbl.setVerticalAlignment(JLabel.TOP);
			return lbl;
		}
		
		JLabel badge = new JLabel("공지");
		badge.setOpaque(true);
		badge.setBackground(Theme.ACCENT);
		badge.setForeground(Theme.TEXT_ON_COLOR);
		badge.setFont(new Font(Theme.FONT, Font.BOLD, 11));
		badge.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
		badge.setVerticalAlignment(JLabel.TOP);
		return badge;
		
		
	}	private JButton createExpandButton() {
		ImageIcon icon = loadScaledIcon("/images/notice.png", 18, 18);
		JButton btn = (icon != null) ? new JButton(icon) : new JButton("공지");
		btn.setToolTipText("공지 펼치기");
		btn.setFont(new Font(Theme.FONT, Font.BOLD, 11));
		btn.setBackground(Theme.ACCENT);
		btn.setForeground(Theme.TEXT_ON_COLOR);
		btn.setFocusPainted(false);
		btn.setBorderPainted(false);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		btn.setPreferredSize(new Dimension(icon != null ? 32 : 52 , 26));
		return btn;
	}
	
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
