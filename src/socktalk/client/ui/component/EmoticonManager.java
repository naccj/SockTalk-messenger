package socktalk.client.ui.component;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Image;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.ImageIcon;

public class EmoticonManager {
	public static final String[] NAMES = {
		"angry", "anxious_sweat", "blushing", "check",
		"crying", "fearful", "glasses", "googly_eyes",
		"happy_tears", "open_mouth", "thinking", "thumbs_up",
		"without_a_mouth"
	};
	
	private static final int PICKER_SIZE = 32;
	private static final int BUBBLE_SIZE = 22;
	
	private static final Map<String, ImageIcon> PICKER_ICONS = new LinkedHashMap<>();
	private static final Map<String, ImageIcon> BUBBLE_ICONS = new LinkedHashMap<>();
	
	static {
		for (String name : NAMES) {
			String path = "/emoticons/" + name + ".png";
			PICKER_ICONS.put(name,  loadScaledIcon(path, PICKER_SIZE, PICKER_SIZE));
			BUBBLE_ICONS.put(name, loadScaledIcon(path, BUBBLE_SIZE, BUBBLE_SIZE));
		}
	}
	
	// 팝업용 아이콘
	public static ImageIcon getPickerIcon(String name) {
		return PICKER_ICONS.get(name);
	}
	
	// 말풍선용 아이콘
	public static ImageIcon getIcon(String name) {
		return BUBBLE_ICONS.get(name);
	}
	
	// 방 목록 미리보기용: 내용 전체가 등록된 ":이름:" 하나일 때만 true
	public static boolean isEmoticonMessage(String content) {
		if (content == null) {
			return false;
		}
		
		String trimmed = content.trim();
		if (trimmed.length() < 3 || !trimmed.startsWith(":") || !trimmed.endsWith(":")) {
			return false;
		}
		
		String name = trimmed.substring(1, trimmed.length() - 1);
		if (name.contains(":")) {
			return false;
		}
		return BUBBLE_ICONS.get(name) != null;
	}
	
	private static ImageIcon loadScaledIcon(String path, int width, int height) {
		URL imgUrl = EmoticonManager.class.getResource(path);
		if (imgUrl == null) {
			return null;
		}
		
		Image origin = new ImageIcon(imgUrl).getImage();
		return new ImageIcon(origin) {
			@Override
			public int getIconWidth() {
				return width;
			}
			
			@Override
			public int getIconHeight() {
				return height;
			}
			
			@Override
			public synchronized void paintIcon(Component c, Graphics g, int x, int y) {
				g.drawImage(origin, x, y, width, height, c);
			}
		};
	}
}
