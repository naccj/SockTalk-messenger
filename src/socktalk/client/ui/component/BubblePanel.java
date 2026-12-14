package socktalk.client.ui.component;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import socktalk.client.Theme;

// 채팅창에 한 줄씩 쌓이는 텍스트, 이모티콘, 파일 말풍선 컴포넌트
public class BubblePanel extends JPanel{
	private static final int MAX_BUBBLE_WIDTH = 220; // 줄바꿈용 변수
	
	// 내 메시지는 오른쪽 정렬, 상대 메시지는 왼쪽 정렬
	private BubblePanel(boolean isMine) {
		super(new FlowLayout(isMine ? FlowLayout.RIGHT: FlowLayout.LEFT, 0, 0));
		setOpaque(false);
		setMaximumSize(new Dimension(Short.MAX_VALUE, Short.MAX_VALUE));
	}
	
	// 외부 도움(블로그): 내가 보낸 메시지(오), 상대방 메시지(왼) 말풍선 레이아웃 분리
	public static BubblePanel myMessage(String content, String time) {
		BubblePanel row = new BubblePanel(true);
		
		JPanel bubbleLine = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
		bubbleLine.setOpaque(false);
		
		bubbleLine.add(createTimeLabel(time));
		bubbleLine.add(createTextBubble(content, true));
		
		row.add(bubbleLine);
		return row;
	}
	
	// 외부 도움(블로그): 상대 이름 아래에 말풍선, 시간 배치
	public static BubblePanel otherMessage(String senderName, String content, String time) {
		BubblePanel row = new BubblePanel(false);
		
		JPanel messageBox = new JPanel();
		messageBox.setLayout(new BoxLayout(messageBox, BoxLayout.Y_AXIS));
		messageBox.setOpaque(false);
		
		JLabel nameLbl = new JLabel(senderName);
		nameLbl.setFont(new Font(Theme.FONT, Font.BOLD, 11));
		nameLbl.setForeground(Theme.TEXT);
		nameLbl.setBorder(BorderFactory.createEmptyBorder(0, 4, 3, 0));
		nameLbl.setAlignmentX(LEFT_ALIGNMENT);
		
		JPanel bubbleLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		bubbleLine.setOpaque(false);
		bubbleLine.setAlignmentX(LEFT_ALIGNMENT);
		
		bubbleLine.add(createTextBubble(content, false));
		bubbleLine.add(createTimeLabel(time));
		
		messageBox.add(nameLbl);
		messageBox.add(bubbleLine);
		row.add(messageBox);
		return row;
	}
	
	// 내가 보낸 파일
	public static BubblePanel myFileMessage(String fileName, String sizeText, String time, ActionListener onDownload) {
		BubblePanel row = new BubblePanel(true);
		
		JPanel bubbleLine = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
		bubbleLine.setOpaque(false);
		
		bubbleLine.add(createTimeLabel(time));
		bubbleLine.add(createFileBubble(fileName, sizeText, true, onDownload));
		
		row.add(bubbleLine);
		return row;
	}
	
	// 상대방이 보낸 파일
	public static BubblePanel otherFileMessage(String senderName, String fileName, String sizeText, String time, ActionListener onDownload) {
		BubblePanel row = new BubblePanel(false);
		
		JPanel messageBox = new JPanel();
		messageBox.setLayout(new BoxLayout(messageBox, BoxLayout.Y_AXIS));
		messageBox.setOpaque(false);
		
		JLabel nameLbl = new JLabel(senderName);
		nameLbl.setFont(new Font(Theme.FONT, Font.BOLD, 11));
		nameLbl.setForeground(Theme.TEXT);
		nameLbl.setBorder(BorderFactory.createEmptyBorder(0, 4, 3, 0));
		nameLbl.setAlignmentX(LEFT_ALIGNMENT);
		
		JPanel bubbleLine = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		bubbleLine.setOpaque(false);
		bubbleLine.setAlignmentX(LEFT_ALIGNMENT);
		
		bubbleLine.add(createFileBubble(fileName, sizeText, false, onDownload));
		bubbleLine.add(createTimeLabel(time));
		
		messageBox.add(nameLbl);
		messageBox.add(bubbleLine);
		row.add(messageBox);
		return row;
	}
	
	// 파일 정보 + [저장] 버튼 말풍선
	private static JPanel createFileBubble(String fileName, String sizeText, boolean isMine, ActionListener onDownload) {
		JPanel bubble = new JPanel(new BorderLayout(10, 4));
		bubble.setBackground(isMine ? Theme.PRIMARY : Theme.SURFACE);
		bubble.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(isMine ? Theme.PRIMARY : Theme.SUB, 1, true),
				BorderFactory.createEmptyBorder(8, 12, 8, 12)
		));
		
		JPanel infoPanel = new JPanel(new BorderLayout(0, 2));
		infoPanel.setOpaque(false);
		
		JLabel nameLbl = new JLabel(fileName);
		nameLbl.setFont(new Font(Theme.FONT, Font.BOLD, 12));
		nameLbl.setForeground(isMine ? Theme.TEXT_ON_COLOR : Theme.TEXT);
		
		JLabel sizeLbl = new JLabel(sizeText);
		sizeLbl.setFont(new Font(Theme.FONT, Font.PLAIN, 10));
		sizeLbl.setForeground(isMine ? Theme.TEXT_ON_COLOR : Theme.TEXT_MUTED);
		
		infoPanel.add(nameLbl, BorderLayout.NORTH);
		infoPanel.add(sizeLbl, BorderLayout.SOUTH);
		
		JButton saveBtn = new JButton("저장");
		saveBtn.setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		saveBtn.setBackground(isMine ? Theme.SURFACE : Theme.SUB);
		saveBtn.setForeground(Theme.TEXT);
		saveBtn.setFocusPainted(false);
		saveBtn.setBorderPainted(false);
		saveBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		if (onDownload != null) {
			saveBtn.addActionListener(onDownload);
		}
		
		bubble.add(infoPanel, BorderLayout.CENTER);
		bubble.add(saveBtn, BorderLayout.EAST);
		return bubble;
	}
	
	
	// 외부 도움(공식문서): SimpleAttributeSet/StyleConstants로 텍스트 스타일 지정
	private static JPanel createTextBubble(String text, boolean isMine) {
		JPanel bubble = new JPanel(new BorderLayout());
		bubble.setBackground(isMine ? Theme.PRIMARY : Theme.SURFACE);
		bubble.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(isMine ? Theme.PRIMARY : Theme.SUB, 1, true),
				BorderFactory.createEmptyBorder(8, 12, 8, 12)
		));
		
		DefaultStyledDocument doc = new DefaultStyledDocument();
		JTextPane textPane = new JTextPane(doc);
		textPane.setEditable(false);
		textPane.setFocusable(false);
		textPane.setOpaque(false);
		textPane.setBorder(null);
		
		SimpleAttributeSet textStyle = new SimpleAttributeSet();
		StyleConstants.setFontFamily(textStyle, Theme.FONT);
		StyleConstants.setFontSize(textStyle, 13);
		StyleConstants.setForeground(textStyle, isMine ? Theme.TEXT_ON_COLOR : Theme.TEXT);
		
		fillTextWithEmoticons(textPane, doc, text, textStyle);
		
		// 외부 도움(AI): 짧은 글은 내용 폭만큼, 긴 글일 때는 MAX_BUBBLE_WIDTH로 자동 줄바꿈
		Dimension pref = textPane.getPreferredSize();
		if (pref.width > MAX_BUBBLE_WIDTH) {
			textPane.setSize(new Dimension(MAX_BUBBLE_WIDTH, Short.MAX_VALUE));
			textPane.setPreferredSize(new Dimension(MAX_BUBBLE_WIDTH, textPane.getPreferredSize().height));
		}
		
		bubble.add(textPane, BorderLayout.CENTER);
		return bubble;
	}
	
	// 외부 도움(AI): ":이름:" 토큰을 찾아 등록된 이모티콘만 insertIcon, 나머지는 글자 그대로 삽입
	private static void fillTextWithEmoticons(JTextPane textPane, DefaultStyledDocument doc, String text, SimpleAttributeSet style) {
		int idx = 0;
		while (idx < text.length()) {
			int start = text.indexOf(':', idx);
			if (start == -1) {
				insertText(doc, text.substring(idx), style);
				break;
			}
			int end = text.indexOf(':', start + 1);
			if (end == -1) {
				insertText(doc, text.substring(idx), style);
				break;
			}
			
			String name = text.substring(start + 1, end);
			ImageIcon icon = EmoticonManager.getIcon(name);
			if (icon != null) {
				if (start > idx) {
					insertText(doc, text.substring(idx, start), style);
				}
				textPane.setCaretPosition(doc.getLength());
				textPane.insertIcon(icon);
				idx = end + 1;
			}else {
				// 목록에 없는 이름은 ':'까지만 글자로 넣고 다음 ':'부터 다시 탐색
				insertText(doc, text.substring(idx, start + 1), style);
				idx = start + 1;
			}
		}
	}
	
	private static void insertText(StyledDocument doc, String str, SimpleAttributeSet style) {
		try{
			doc.insertString(doc.getLength(), str, style);
		}catch (BadLocationException e) {
			// 끝 위치에만 삽입하므로 정상 시 미발생
		}
			
	}
	
	private static JLabel createTimeLabel(String time) {
	JLabel timeLbl = new JLabel(time);
	timeLbl.setFont(new Font(Theme.FONT, Font.PLAIN, 10));
	timeLbl.setForeground(Theme.TEXT);
	
	return timeLbl;
	}
}
