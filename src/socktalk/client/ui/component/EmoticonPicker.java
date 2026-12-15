package socktalk.client.ui.component;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

import socktalk.client.Theme;

// 외부 도움(공식문서, 블로그): 이모티콘 선택 팝업 및 버튼 이미지 배치
public class EmoticonPicker extends JPopupMenu{
	// 선택된 이모티콘 이름을 actionCommand로 전달하기 위해 외부 ActionListener를 받음
	public EmoticonPicker(ActionListener onSelect) {
		setBackground(Theme.SURFACE);
		setBorder(BorderFactory.createLineBorder(Theme.DIVIDER, 1));
		
		JPanel grid = new JPanel(new GridLayout(0, 4, 6, 6));
		grid.setBackground(Theme.SURFACE);
		grid.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		
		for (String name : EmoticonManager.NAMES) {
			ImageIcon icon = EmoticonManager.getPickerIcon(name);
			JButton btn = (icon != null) ? new JButton(icon) : new JButton(name);
			btn.setActionCommand(name);
			btn.setToolTipText(":" + name + ":");
			btn.setFont(new Font(Theme.FONT, Font.PLAIN, 10));
			btn.setBackground(Theme.SURFACE);
			btn.setForeground(Theme.TEXT);
			btn.setFocusPainted(false);
			btn.setBorderPainted(false);
			btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
			btn.setPreferredSize(new Dimension(48, 48));
			btn.addActionListener(new ActionListener() {				@Override
				public void actionPerformed(ActionEvent e) {
					setVisible(false);
					if (onSelect != null) {
						onSelect.actionPerformed(e);
					}
				}
			});
			grid.add(btn);
		}
		add(grid);
	}
}
