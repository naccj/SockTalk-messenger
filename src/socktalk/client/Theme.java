package socktalk.client;

import java.awt.Color;

// 외부 도움(공식문서): 클라이언트 전역 색상, 폰트 상수 관리
public class Theme {
	public final static Color BG = Color.decode("#E5E8E2");				// 사이드바, 보조 배경
	public final static Color SUB = Color.decode("#CDE4E3");			// 메인 화면 흰 바탕
	public final static Color ACCENT = Color.decode("#3AABD1");			// 강조
	public final static Color PRIMARY = Color.decode("#668CAF");		// 주요 버튼
	public final static Color TEXT = Color.decode("#1F2A36");			// 기본 글자
	public final static Color TEXT_ON_COLOR = Color.decode("#101820");	// 주요색 위 글자
	
	public final static Color SURFACE = Color.WHITE;					// 보조 버튼, 선택 행 강조
	public final static Color DIVIDER = Color.decode("#CDE4E3");		// 구분선
	public final static Color TEXT_MUTED = Color.decode("#8C96A0");		// 부서 헤더, 보조 글자
	
	// 활동 상태 색상
	public final static Color STATUS_AVAILABLE = Color.decode("#22A06B");	// 대화가능
	public final static Color STATUS_AWAY = Color.decode("#D49B00");		// 자리비움
	public final static Color STATUS_BUSY = Color.decode("#E5484D");		// 다른용무중
	public final static Color STATUS_DND = Color.decode("#7E57C2");			// 방해 금지
	public final static Color STATUS_OFFLINE = Color.decode("#A0AAB4");		// 오프라인
	
	public final static String FONT = "맑은 고딕";
}
