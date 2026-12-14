package socktalk.client.ui;

import java.awt.Dimension;
import java.awt.Font;

import javax.swing.JComboBox;

import socktalk.client.Theme;
import socktalk.client.net.ConnectionManager;
import socktalk.common.Message;
import socktalk.common.Protocol;

// 외부 도움(공식문서): JComboBox를 기반으로 내 활동 상태 선택 드롭다운(변경 시 서버로 STATUS 전송)
public class StatusMenu extends JComboBox<String> {
	// 화면 표시용 한글 라벨과 전송용 영문 코드를 1:1 매칭
	private static final String[] LABELS = {"대화가능", "자리비움", "다른용무중", "방해금지"};
	private static final String[] CODES = {"AVAILABLE", "AWAY", "BUSY", "DND"};
	
	public StatusMenu(ConnectionManager cm) {
		super(LABELS);
		setFont(new Font(Theme.FONT, Font.PLAIN, 11));
		setBackground(Theme.SURFACE);
		setForeground(Theme.TEXT);
		setPreferredSize(new Dimension(94, 24));
		
		// 선택이 바뀌면 해당 인덱스의 상태 코드를 서버에 즉시 전송
		addActionListener(e -> {
			if (cm == null) {
				return;
			}
			int idx = getSelectedIndex();
			if (idx >= 0 && idx < CODES.length) {
				cm.send(new Message(Protocol.STATUS, CODES[idx]));
			}
		});
	}
	
	public String getSelectedStatusCode() {
		int idx = getSelectedIndex();
		return (idx >= 0 && idx < CODES.length) ? CODES[idx] : "AVAILABLE"; 
	}

}
