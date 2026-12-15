package socktalk.client.net;

import socktalk.common.Message;

// 네트워크 수신 스레드(ConnectionManager)와 Swing 화면을 분리하기 위한 콜백 인터페이스
public interface MessageListener {
	// 서버로부터 메시지 한 줄을 디코딩해 수신했을 때 호출
	void onMessage(Message message);
	// 서버와의 연결이 끊어졌을 때 호출
	void onDisconnected();
}
