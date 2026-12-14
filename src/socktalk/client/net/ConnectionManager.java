package socktalk.client.net;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import java.util.logging.Level;
import java.util.logging.Logger;

import socktalk.common.Message;

// 서버와의 제어 채널 TCP 소켓 연결, 송수신, 종료를 담당하는 통신 관리자
public class ConnectionManager {
	// 외부 도움(공식문서): java.util.logging.Logger 로깅
	private static final Logger logger = Logger.getLogger(ConnectionManager.class.getName());
	private Socket socket;
	
	private String serverAddress;
	private int serverPort;
	
	private BufferedReader in;
	private PrintWriter out;
	
	private MessageListener listener;
	// 외부 도움(블로그): volatile로 수신 스레드와 UI 스레드 간 연결 상태 변경 즉시 공유
	private volatile boolean connected = false;
	
	public ConnectionManager(String serverAddress, int serverPort) {
		this.serverAddress = serverAddress;
		this.serverPort = serverPort;
	}
	
	// 현재 화면(LoginFrame -> MainFrame)에 맞춰 수신 대상 교체
	public void setMessageListener(MessageListener listener) {
		this.listener = listener;
	}
	
	public boolean isConnected() {
		return connected && socket != null && !socket.isClosed();
	}
	
	// 별도 파일 전송 소켓(FileTransferClient)이 같은 서버 호스트에 접속할 수 있도록 주소 반환
	public String getServerAddress() {
		return serverAddress;
	}
	
	// 서버에 TCP 연결(3초 타임 아웃)을 맺고 입출력 스트림과 수신 스레드 시작
	public void connectToServer() throws UnknownHostException, IOException{
		socket = new Socket();
		SocketAddress sa = new InetSocketAddress(serverAddress, serverPort);
		socket.connect(sa, 3000);
		
		in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
		out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
		connected = true;
		
		startReceiveThread();
	}
	
	// 서버 메시지를 한 줄씩 읽어 MessageListener로 전달하는 전용 수신 스레드 시작
	private void startReceiveThread() {
		Thread receiveThread = new Thread(() -> {
			try {
				String line;
				while (connected && (line = in.readLine()) != null) {
					Message message = Message.decode(line);
					if(message != null && listener != null) {
						listener.onMessage(message);
					}
			}
		} catch (IOException e) {
			if(connected) {
				logger.log(Level.WARNING, "서버 연결이 끊어졌습니다.", e);
			}
			
		} finally {
			// 직접 disconnect()한 경우가 아닌 예기치 않은 단절일 때만 UI에 연결 끊김 알림
			boolean wasConnected = connected;
			disconnect();
			if (wasConnected && listener != null) {
				listener.onDisconnected();
			}
		}
	}, "Client-Receive-Thread");
	
	// 외부 도움(공식 문서): 창 종료 시 백그라운드 수신 스레드가 프로그램 종료를 막지 않도록 데몬 스레드 설정
	receiveThread.setDaemon(true);
	receiveThread.start();
}
	// 외부 도움(공식문서): 여러 스레드가 동시에 소켓 출력에 쓰지 못하도록 synchronized로 보호
	public synchronized void send(Message message) {
		if (!isConnected() || out == null || message == null) {
			return;
		}
		out.println(message.encode());
	}
	
	// 스트림과 소켓을 순서대로 닫아 연결 자원 정리
	public void disconnect() {
		connected = false;
		try {
			if(in != null) in.close();
		}catch(IOException ignored) {
			// 종료 중 스트림/소켓 닫기 오류는 무시
		}
		if (out != null) {
			out.close();
		}
		try {
			if(socket != null && !socket.isClosed()) {
				socket.close();
			}
		}catch(IOException ignored) {
			// 종료 중 소켓 닫기 오류는 무시
		}
	}

}
