package socktalk.client.ui.component;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Image;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.ImageIcon;

// 이모티콘 리소스를 시작할 때 한 번만 미리 불러와 저장해 두고 재사용하는 관리 클래스
public class EmoticonManager {
	// 파일명이자 채팅 내 ":이름:" 토큰과 팝업 표시 순서를 결정하는 목록
	public static final String[] NAMES = {
		"angry", "anxious_sweat", "blushing", "check",
		"crying", "fearful", "glasses", "googly_eyes",
		"happy_tears", "open_mouth", "thinking", "thumbs_up",
		"without_a_mouth"
	};
	
	private static final int PICKER_SIZE = 32;
	private static final int BUBBLE_SIZE = 22;
	
	// 외부 도움(공식 문서): LinkedHashMap으로 NAMES 배열의 등록 순서를 유지하며 아이콘 저장
	private static final Map<String, ImageIcon> PICKER_ICONS = new LinkedHashMap<>();
	private static final Map<String, ImageIcon> BUBBLE_ICONS = new LinkedHashMap<>();
	
	// 클래스 로드 시 resources/emoticons/ 경로의 이미지를 미리 불러와 저장
	// 외부 도움(블로그): static {} 정적 초기화 블록 => 클래스를 처음 사용할 때 1회 먼저 실행되어
	// 				PNG 13개를 미리 저장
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
	
	// 외부 도움(AI): 원본 화질은 최대한 유지하며 이미지 사이즈를 줄여 삽입하기 위해 
	//				크기를 불러오고 다시 그림(오버라이드)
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
