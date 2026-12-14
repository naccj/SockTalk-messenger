package socktalk.client;

import javax.swing.SwingUtilities;

import socktalk.client.net.ConnectionManager;
import socktalk.client.ui.LoginFrame;

// 클라이언트 진입점: 서버 접속 관리자를 생성하고 로그인 화면을 띄움
public class ClientMain {
	public static void main(String[] args) {
		String serverAddress = "localhost";
		int serverPort = 54321;
		
		ConnectionManager cm = new ConnectionManager(serverAddress, serverPort);
		
		// 외부 도움(공식문서): Swing 컴포넌트 생성은 스레드 안전을 위해 invokeLater에서 실행
		SwingUtilities.invokeLater(() -> {
			LoginFrame frame = new LoginFrame(cm);
			frame.setVisible(true);
		});
	}
}
